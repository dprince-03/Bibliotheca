package org.bibliotheca.library.application;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.bibliotheca.library.application.ApplicationStore.Full;
import org.bibliotheca.library.application.ApplicationStore.QueuePosition;
import org.bibliotheca.library.application.ApplicationStore.Summary;
import org.bibliotheca.library.application.Refused.Kind;
import org.bibliotheca.library.domain.Decision;
import org.bibliotheca.library.domain.Registration;
import org.bibliotheca.library.domain.TenantStatus;
import org.bibliotheca.library.domain.TenantType;
import org.bibliotheca.platform.ids.Ids;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/** Registering a library or school (LIB-01), and deciding it (LIB-02). */
@Service
public class Applications {

  static final int MAX_UNDECIDED = 5;

  private final ApplicationStore store;
  private final Scopes scopes;
  private final LibraryEvents events;
  private final AuditTrail audit;
  private final TransactionTemplate transactions;
  private final Clock clock;

  public Applications(
      ApplicationStore store,
      Scopes scopes,
      LibraryEvents events,
      AuditTrail audit,
      TransactionTemplate transactions,
      Clock clock) {
    this.store = store;
    this.scopes = scopes;
    this.events = events;
    this.audit = audit;
    this.transactions = transactions;
    this.clock = clock;
  }

  public Full create(UUID applicant, TenantType type, Registration form) {
    return transactions.execute(status -> {
      store.lockApplicant(applicant);
      if (store.undecided(applicant) >= MAX_UNDECIDED) {
        throw new Refused(
            Kind.RULE,
            "TOO_MANY_APPLICATIONS",
            "You already have " + MAX_UNDECIDED + " applications that are not decided.");
      }
      UUID id = Ids.newId();
      store.create(id, Ids.newId(), type, applicant, form, now());
      return store.find(id).orElseThrow();
    });
  }

  public List<Summary> mine(UUID applicant, UUID before, int limit) {
    return transactions.execute(status -> store.ofApplicant(applicant, before, limit));
  }

  /** Platform staff only; the caller checks the role. */
  public List<Summary> queue(Set<TenantStatus> statuses, QueuePosition after, int limit) {
    return transactions.execute(status -> {
      scopes.review();
      return store.queue(statuses, after, limit);
    });
  }

  /**
   * @param reviewer whether the caller holds the platform staff role
   */
  public Full get(UUID caller, boolean reviewer, UUID id) {
    return transactions.execute(status -> {
      if (reviewer) {
        scopes.review();
      }
      Full found = store.find(id).orElseThrow(Refused::notFound);
      Summary s = found.summary();
      boolean own = s.applicantId().equals(caller);
      if (!own && !(reviewer && s.submittedAt() != null)) {
        throw Refused.notFound();
      }
      return found;
    });
  }

  public Full replace(UUID applicant, UUID id, int version, Registration form) {
    return transactions.execute(status -> {
      Summary current = own(applicant, id);
      requireEditable(current);
      if (current.version() != version) {
        throw Refused.stale();
      }
      store.replace(current, form, now());
      return store.find(id).orElseThrow();
    });
  }

  public Full submit(UUID applicant, boolean emailVerified, UUID id) {
    return transactions.execute(status -> {
      Summary current = own(applicant, id);
      requireEditable(current);
      if (!emailVerified) {
        throw new Refused(Kind.FORBIDDEN, "EMAIL_NOT_VERIFIED", "Verify your email address first.");
      }
      Full full = store.find(id).orElseThrow();
      Registration form =
          new Registration(
              current.name(),
              current.country(),
              full.branches().stream().map(ApplicationStore.SavedBranch::details).toList(),
              full.documents());
      if (!form.complete()) {
        throw new Refused(
            Kind.RULE,
            "APPLICATION_INCOMPLETE",
            "Add at least one branch, an address and location for each, and a document.");
      }
      store.submitted(current, now());
      return store.find(id).orElseThrow();
    });
  }

  public void delete(UUID applicant, UUID id) {
    transactions.executeWithoutResult(status -> {
      Summary current = own(applicant, id);
      if (current.status() != TenantStatus.DRAFT) {
        throw notEditable();
      }
      store.delete(current);
    });
  }

  /** Platform staff only; the caller checks the role. */
  public Full startReview(UUID reviewer, UUID id) {
    return transactions.execute(status -> {
      Summary current = waiting(reviewer, id);
      if (current.status() == TenantStatus.SUBMITTED) {
        store.inReview(current, reviewer, now());
      } else if (!reviewer.equals(current.reviewerId())) {
        throw new Refused(Kind.CONFLICT, "REVIEW_TAKEN", "Someone else is reviewing this.");
      }
      return store.find(id).orElseThrow();
    });
  }

  /**
   * Platform staff only; the caller checks the role. Anyone with it may decide, even while a
   * colleague has the review, so an absent colleague holds nothing up.
   */
  public Full decide(UUID reviewer, UUID id, Decision decision) {
    return transactions.execute(status -> {
      Summary current = waiting(reviewer, id);
      store.decided(current, decision, reviewer, now());
      events.applicationDecided(
          current.tenantId(), current.type(), decision.outcome(), current.applicantId());
      audit.byPerson(
          decision.outcome().auditAction(),
          reviewer,
          current.tenantId(),
          "library_application",
          id,
          decision.reasonCode());
      return store.find(id).orElseThrow();
    });
  }

  /**
   * The person's account was erased. What they registered and nobody approved goes with it; an
   * approved library stays, because it belongs to the organisation.
   */
  public void accountDeleted(UUID accountId) {
    transactions.executeWithoutResult(status -> {
      scopes.account(accountId);
      store.deleteUnapproved(accountId);
    });
  }

  private Summary own(UUID applicant, UUID id) {
    return store
        .lock(id)
        .filter(s -> s.applicantId().equals(applicant))
        .orElseThrow(Refused::notFound);
  }

  private Summary waiting(UUID reviewer, UUID id) {
    scopes.review();
    Summary current =
        store.lock(id).filter(s -> s.submittedAt() != null).orElseThrow(Refused::notFound);
    if (current.applicantId().equals(reviewer)) {
      throw new Refused(
          Kind.FORBIDDEN, "OWN_APPLICATION", "Someone else has to review your own application.");
    }
    if (!current.status().waiting()) {
      throw new Refused(
          Kind.CONFLICT, "APPLICATION_NOT_WAITING", "This application is not waiting for staff.");
    }
    return current;
  }

  private static void requireEditable(Summary current) {
    if (!current.status().editable()) {
      throw notEditable();
    }
  }

  private static Refused notEditable() {
    return new Refused(
        Kind.CONFLICT, "APPLICATION_NOT_EDITABLE", "This application can no longer be changed.");
  }

  /** PostgreSQL keeps microseconds; anything finer would differ when read back. */
  private Instant now() {
    return clock.instant().truncatedTo(ChronoUnit.MICROS);
  }
}

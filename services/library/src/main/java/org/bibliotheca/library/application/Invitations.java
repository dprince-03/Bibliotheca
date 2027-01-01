package org.bibliotheca.library.application;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import org.bibliotheca.library.application.InvitationStore.Invitation;
import org.bibliotheca.library.application.Refused.Kind;
import org.bibliotheca.library.application.TenantStore.Tenant;
import org.bibliotheca.library.domain.EmailAddress;
import org.bibliotheca.library.domain.InvalidValue;
import org.bibliotheca.platform.ids.Ids;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/** Inviting people to work for an organisation, and their accepting (ACC-09). */
@Service
public class Invitations {

  static final Duration VALID_FOR = Duration.ofDays(7);
  static final Duration KEPT_FOR = Duration.ofDays(30);
  static final int MAX_A_DAY = 100;
  static final int MAX_A_DAY_TO_ONE = 5;

  private static final String TARGET = "staff_invitation";

  /** What accepting gives. */
  public record Offer(UUID tenantId, String tenantName, String role) {}

  public enum Status {
    OPEN,
    ACCEPTED,
    REVOKED,
    EXPIRED
  }

  private final InvitationStore store;
  private final TenantStore tenants;
  private final InvitationMessages messages;
  private final Scopes scopes;
  private final LibraryEvents events;
  private final AuditTrail audit;
  private final TransactionTemplate transactions;
  private final Clock clock;
  private final SecureRandom random = new SecureRandom();

  public Invitations(
      InvitationStore store,
      TenantStore tenants,
      InvitationMessages messages,
      Scopes scopes,
      LibraryEvents events,
      AuditTrail audit,
      TransactionTemplate transactions,
      Clock clock) {
    this.store = store;
    this.tenants = tenants;
    this.messages = messages;
    this.scopes = scopes;
    this.events = events;
    this.audit = audit;
    this.transactions = transactions;
    this.clock = clock;
  }

  public Status status(Invitation i) {
    if (i.acceptedBy() != null) {
      return Status.ACCEPTED;
    }
    if (i.revoked()) {
      return Status.REVOKED;
    }
    return clock.instant().isBefore(i.expiresAt()) ? Status.OPEN : Status.EXPIRED;
  }

  /**
   * Saved first and sent after, outside the transaction, so no database connection waits for
   * another service. If it cannot be sent it is removed again, and the one it replaced works again.
   */
  public Invitation invite(Staff staff, EmailAddress email, String role) {
    staff.owner();
    byte[] secret = new byte[32];
    random.nextBytes(secret);
    String token = Base64.getUrlEncoder().withoutPadding().encodeToString(secret);
    byte[] emailHash = sha256(email.key());
    UUID tenantId = staff.tenantId();

    record Made(Invitation invitation, Tenant tenant) {}
    Made made =
        transactions.execute(status -> {
          Tenant tenant = tenants.find(tenantId).orElseThrow(Refused::notFound);
          if (role == null || !tenant.type().invitableRoles().contains(role)) {
            throw new InvalidValue(
                "ROLE_INVALID",
                "The role must be one of: "
                    + String.join(", ", tenant.type().invitableRoles())
                    + ".");
          }
          Instant now = now();
          store.lock(tenantId);
          Instant dayAgo = now.minus(1, ChronoUnit.DAYS);
          if (store.sentSince(tenantId, dayAgo) >= MAX_A_DAY
              || store.sentSince(tenantId, emailHash, dayAgo) >= MAX_A_DAY_TO_ONE) {
            throw new Refused(
                Kind.TOO_MANY, "TOO_MANY_INVITATIONS", "Too many invitations today. Try tomorrow.");
          }
          store.revokeOpen(tenantId, emailHash, now);
          Invitation i =
              new Invitation(
                  Ids.newId(), tenantId, role, email.hint(), now, now.plus(VALID_FOR), null, false);
          store.create(i, emailHash, sha256(token), staff.accountId());
          return new Made(i, tenant);
        });
    if (!messages.send(email, token, made.tenant().name(), role)) {
      transactions.executeWithoutResult(status -> {
        store.lock(tenantId);
        store.delete(tenantId, made.invitation().id());
        store.reopen(tenantId, emailHash, made.invitation().createdAt());
      });
      throw new Refused(
          Kind.UNAVAILABLE, "INVITATION_NOT_SENT", "It could not be sent. Try again later.");
    }
    // Only now is it true that it was sent.
    transactions.executeWithoutResult(status ->
        audit.byPerson(
            "library.staff-invitation.sent",
            staff.accountId(),
            tenantId,
            TARGET,
            made.invitation().id(),
            null));
    return made.invitation();
  }

  public List<Invitation> list(Staff staff, UUID before, int limit) {
    staff.owner();
    return transactions.execute(status -> store.list(staff.tenantId(), before, limit));
  }

  public void revoke(Staff staff, UUID id) {
    staff.owner();
    transactions.executeWithoutResult(status -> {
      if (!store.revoke(staff.tenantId(), id, now())) {
        throw Refused.notFound();
      }
      audit.byPerson(
          "library.staff-invitation.revoked",
          staff.accountId(),
          staff.tenantId(),
          TARGET,
          id,
          null);
    });
  }

  /** What the link is for, before the person agrees to it. */
  public Offer preview(String token) {
    return transactions.execute(status -> {
      Invitation i = held(token);
      if (status(i) != Status.OPEN) {
        throw notValid();
      }
      return offer(i);
    });
  }

  /**
   * The person takes the role. users grants it when it hears the event. The same person accepting
   * again gets the same answer, so a lost reply can be retried.
   */
  public Offer accept(UUID accountId, boolean emailVerified, String token) {
    if (!emailVerified) {
      throw new Refused(Kind.FORBIDDEN, "EMAIL_NOT_VERIFIED", "Verify your email address first.");
    }
    return transactions.execute(status -> {
      Invitation i = held(token);
      if (accountId.equals(i.acceptedBy())) {
        return offer(i);
      }
      scopes.tenant(i.tenantId());
      if (!store.accept(i.tenantId(), i.id(), accountId, now())) {
        // Two taps at once: the other one may have accepted it for the same person.
        if (store
            .byToken(sha256(token))
            .filter(n -> accountId.equals(n.acceptedBy()))
            .isPresent()) {
          return offer(i);
        }
        throw notValid();
      }
      events.invitationAccepted(i.tenantId(), i.id(), accountId, i.role());
      audit.byPerson(
          "library.staff-invitation.accepted", accountId, i.tenantId(), TARGET, i.id(), null);
      return offer(i);
    });
  }

  /** Removes what ended 30 days ago, in every tenant. */
  public int sweep() {
    return transactions.execute(status -> {
      scopes.sweep();
      return store.deleteEndedBefore(now().minus(KEPT_FOR));
    });
  }

  private Invitation held(String token) {
    byte[] hash = sha256(token == null ? "" : token);
    scopes.invitation(hash);
    return store.byToken(hash).orElseThrow(Invitations::notValid);
  }

  /** The link proves the right to know who sent it, even a school. */
  private Offer offer(Invitation i) {
    scopes.tenant(i.tenantId());
    Tenant tenant = tenants.find(i.tenantId()).orElseThrow(Invitations::notValid);
    return new Offer(tenant.id(), tenant.name(), i.role());
  }

  /** One answer for unknown, used, revoked and expired. */
  private static Refused notValid() {
    return new Refused(
        Kind.NOT_FOUND,
        "INVITATION_NOT_VALID",
        "This invitation no longer works. Ask for another.");
  }

  private Instant now() {
    return clock.instant().truncatedTo(ChronoUnit.MICROS); // as PostgreSQL keeps it
  }

  private static byte[] sha256(String text) {
    try {
      return MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException(e); // every Java has it
    }
  }
}

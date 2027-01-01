package org.bibliotheca.library.application;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.bibliotheca.library.domain.BranchDetails;
import org.bibliotheca.library.domain.Decision;
import org.bibliotheca.library.domain.Registration;
import org.bibliotheca.library.domain.TenantStatus;
import org.bibliotheca.library.domain.TenantType;

/** Applications and the tenants they register. */
public interface ApplicationStore {

  /** One application without its branches and documents. */
  record Summary(
      UUID id,
      UUID tenantId,
      TenantType type,
      String name,
      String country,
      TenantStatus status,
      UUID applicantId,
      UUID reviewerId,
      Instant createdAt,
      Instant submittedAt,
      int version) {}

  record SavedBranch(UUID id, BranchDetails details) {}

  record Decided(Decision decision, Instant at) {}

  record Full(
      Summary summary, List<SavedBranch> branches, List<UUID> documents, Decided lastDecision) {}

  /** Where a page of the queue starts: after this application. */
  record QueuePosition(Instant submittedAt, UUID id) {}

  /** Makes this transaction the only one starting applications for the account. */
  void lockApplicant(UUID accountId);

  int undecided(UUID accountId);

  void create(
      UUID id, UUID tenantId, TenantType type, UUID applicantId, Registration form, Instant now);

  /** Locks the application until the transaction ends. */
  Optional<Summary> lock(UUID id);

  Optional<Full> find(UUID id);

  void replace(Summary current, Registration form, Instant now);

  void submitted(Summary current, Instant now);

  void inReview(Summary current, UUID reviewerId, Instant now);

  void decided(Summary current, Decision decision, UUID reviewerId, Instant now);

  void delete(Summary current);

  /** Newest first. */
  List<Summary> ofApplicant(UUID accountId, UUID beforeOrNull, int limit);

  /** Longest waiting first. */
  List<Summary> queue(Set<TenantStatus> statuses, QueuePosition afterOrNull, int limit);

  /** Deletes what the account registered that was never approved. */
  int deleteUnapproved(UUID accountId);
}

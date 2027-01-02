package org.bibliotheca.library.infrastructure;

import bibliotheca.library.v1.Events.ApplicationDecided;
import bibliotheca.library.v1.Events.PlanChanged;
import bibliotheca.library.v1.Events.StaffInvitationAccepted;
import bibliotheca.library.v1.Events.TenantChanged;
import java.util.UUID;
import org.bibliotheca.library.application.LibraryEvents;
import org.bibliotheca.library.domain.Decision;
import org.bibliotheca.library.domain.Plan;
import org.bibliotheca.library.domain.TenantType;
import org.bibliotheca.platform.outbox.Outbox;
import org.springframework.stereotype.Component;

/** Every event is keyed by tenant, so one tenant's events stay in order. */
@Component
class OutboxLibraryEvents implements LibraryEvents {

  static final String DECIDED = "library.application.decided.v1";
  static final String PLAN_CHANGED = "library.plan.changed.v1";
  static final String TENANT_CHANGED = "library.tenant.changed.v1";
  static final String INVITATION_ACCEPTED = "library.staff-invitation.accepted.v1";

  private final Outbox outbox;
  private final Envelopes envelopes;

  OutboxLibraryEvents(Outbox outbox, Envelopes envelopes) {
    this.outbox = outbox;
    this.envelopes = envelopes;
  }

  @Override
  public void applicationDecided(
      UUID tenantId, TenantType type, Decision.Outcome outcome, UUID ownerAccountId) {
    ApplicationDecided event =
        ApplicationDecided.newBuilder()
            .setEnvelope(envelopes.next(tenantId))
            .setTenantId(tenantId.toString())
            .setDecision(outcome.code())
            .setTenantType(type.code())
            .setOwnerAccountId(ownerAccountId.toString())
            .build();
    outbox.add(DECIDED, tenantId.toString(), event.toByteArray());
  }

  @Override
  public void planChanged(UUID tenantId, Plan plan, String status) {
    PlanChanged event =
        PlanChanged.newBuilder()
            .setEnvelope(envelopes.next(tenantId))
            .setTenantId(tenantId.toString())
            .setPlan(plan.code())
            .setStatus(status)
            .build();
    outbox.add(PLAN_CHANGED, tenantId.toString(), event.toByteArray());
  }

  @Override
  public void tenantChanged(UUID tenantId) {
    TenantChanged event =
        TenantChanged.newBuilder()
            .setEnvelope(envelopes.next(tenantId))
            .setTenantId(tenantId.toString())
            .build();
    outbox.add(TENANT_CHANGED, tenantId.toString(), event.toByteArray());
  }

  @Override
  public void invitationAccepted(UUID tenantId, UUID invitationId, UUID accountId, String role) {
    StaffInvitationAccepted event =
        StaffInvitationAccepted.newBuilder()
            .setEnvelope(envelopes.next(tenantId))
            .setTenantId(tenantId.toString())
            .setInvitationId(invitationId.toString())
            .setAccountId(accountId.toString())
            .setRole(role)
            .build();
    outbox.add(INVITATION_ACCEPTED, tenantId.toString(), event.toByteArray());
  }
}

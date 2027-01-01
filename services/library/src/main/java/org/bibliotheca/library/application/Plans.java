package org.bibliotheca.library.application;

import org.bibliotheca.library.application.PlanStore.Current;
import org.bibliotheca.library.application.Refused.Kind;
import org.bibliotheca.library.domain.Plan;
import org.bibliotheca.library.domain.TenantType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/** The platform plan, apart from approval (LIB-03, LIB-04). Billing is not built. */
@Service
public class Plans {

  private final PlanStore store;
  private final TenantStore tenants;
  private final LibraryEvents events;
  private final AuditTrail audit;
  private final TransactionTemplate transactions;

  public Plans(
      PlanStore store,
      TenantStore tenants,
      LibraryEvents events,
      AuditTrail audit,
      TransactionTemplate transactions) {
    this.store = store;
    this.tenants = tenants;
    this.events = events;
    this.audit = audit;
    this.transactions = transactions;
  }

  public Current get(Staff staff) {
    staff.any();
    return transactions.execute(status ->
        store
            .find(staff.tenantId())
            .orElseThrow(
                () -> new Refused(Kind.NOT_FOUND, "NO_PLAN", "No plan has been chosen yet.")));
  }

  public Current choose(Staff staff, Plan plan) {
    staff.owner();
    return transactions.execute(status -> {
      TenantType type = tenants.find(staff.tenantId()).orElseThrow(Refused::notFound).type();
      if (type != TenantType.LIBRARY) {
        throw new Refused(
            Kind.RULE, "PLAN_NOT_FOR_SCHOOLS", "Plans for schools are not decided yet.");
      }
      if (plan.needsPayment()) {
        throw new Refused(
            Kind.RULE, "PLAN_NEEDS_PAYMENT", "This plan cannot be paid for yet. Use community.");
      }
      if (store.activate(staff.tenantId(), plan)) {
        events.planChanged(staff.tenantId(), plan, "active");
        audit.byPerson(
            "library.plan.changed",
            staff.accountId(),
            staff.tenantId(),
            "tenant",
            staff.tenantId(),
            null);
      }
      return store.find(staff.tenantId()).orElseThrow();
    });
  }
}

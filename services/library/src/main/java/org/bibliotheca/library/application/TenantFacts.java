package org.bibliotheca.library.application;

import java.util.UUID;
import org.bibliotheca.library.application.ApplicationStore.SavedBranch;
import org.bibliotheca.library.application.TenantStore.Tenant;
import org.bibliotheca.library.domain.LoanRules;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/** What other services ask about an approved organisation, schools included. */
@Service
public class TenantFacts {

  /**
   * @param plan null when none was chosen
   */
  public record Facts(Tenant tenant, LoanRules rules, PlanStore.Current plan) {}

  private final TenantStore tenants;
  private final BranchStore branches;
  private final LoanRulesStore rules;
  private final PlanStore plans;
  private final Scopes scopes;
  private final TransactionTemplate transactions;

  public TenantFacts(
      TenantStore tenants,
      BranchStore branches,
      LoanRulesStore rules,
      PlanStore plans,
      Scopes scopes,
      TransactionTemplate transactions) {
    this.tenants = tenants;
    this.branches = branches;
    this.rules = rules;
    this.plans = plans;
    this.scopes = scopes;
    this.transactions = transactions;
  }

  public Facts get(UUID id) {
    return transactions.execute(status -> {
      scopes.tenant(id);
      Tenant tenant = tenants.find(id).orElseThrow(Refused::notFound);
      return new Facts(
          tenant,
          rules.find(id).map(LoanRulesStore.Versioned::rules).orElse(LoanRules.DEFAULTS),
          plans.find(id).orElse(null));
    });
  }

  /** An open branch of an approved organisation. */
  public SavedBranch branch(UUID tenantId, UUID id) {
    return transactions.execute(status -> {
      scopes.tenant(tenantId);
      return tenants
          .find(tenantId)
          .flatMap(t -> branches.find(tenantId, id))
          .map(BranchStore.Versioned::branch)
          .orElseThrow(Refused::notFound);
    });
  }
}

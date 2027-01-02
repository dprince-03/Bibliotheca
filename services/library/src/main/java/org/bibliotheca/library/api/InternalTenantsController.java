package org.bibliotheca.library.api;

import java.util.UUID;
import org.bibliotheca.library.api.LoanRulesController.LoanRulesBody;
import org.bibliotheca.library.application.PlanStore;
import org.bibliotheca.library.application.TenantFacts;
import org.bibliotheca.library.application.TenantFacts.Facts;
import org.bibliotheca.library.domain.LoanRules;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** For other services, with a service token. */
@RestController
@RequestMapping("/v1/internal/tenants/{tenantId}")
class InternalTenantsController {

  record PlanFacts(String plan, String status) {

    static PlanFacts of(PlanStore.Current c) {
      return c == null ? null : new PlanFacts(c.plan().code(), c.status());
    }
  }

  record TenantBody(
      UUID id, String type, String name, String country, LoanRulesBody loanRules, PlanFacts plan) {}

  record BranchBody(UUID id, UUID tenantId, String name) {}

  private final TenantFacts facts;

  InternalTenantsController(TenantFacts facts) {
    this.facts = facts;
  }

  @GetMapping
  TenantBody get(@PathVariable UUID tenantId) {
    Facts f = facts.get(tenantId);
    return new TenantBody(
        f.tenant().id(),
        f.tenant().type().code(),
        f.tenant().name(),
        f.tenant().country(),
        LoanRulesBody.of(f.rules(), f.rules() == LoanRules.DEFAULTS),
        PlanFacts.of(f.plan()));
  }

  @GetMapping("/branches/{id}")
  BranchBody branch(@PathVariable UUID tenantId, @PathVariable UUID id) {
    return new BranchBody(id, tenantId, facts.branch(tenantId, id).details().name());
  }
}

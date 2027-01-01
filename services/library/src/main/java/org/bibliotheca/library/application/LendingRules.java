package org.bibliotheca.library.application;

import org.bibliotheca.library.application.LoanRulesStore.Versioned;
import org.bibliotheca.library.domain.LoanRules;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/** An organisation's loan rules (LIB-08). Version 0 is the platform's defaults. */
@Service
public class LendingRules {

  private static final Versioned DEFAULTS = new Versioned(LoanRules.DEFAULTS, 0);

  private final LoanRulesStore store;
  private final AuditTrail audit;
  private final TransactionTemplate transactions;

  public LendingRules(LoanRulesStore store, AuditTrail audit, TransactionTemplate transactions) {
    this.store = store;
    this.audit = audit;
    this.transactions = transactions;
  }

  public Versioned get(Staff staff) {
    staff.any();
    return transactions.execute(status -> store.find(staff.tenantId()).orElse(DEFAULTS));
  }

  public Versioned replace(Staff staff, int version, LoanRules rules) {
    staff.manager();
    return transactions.execute(status -> {
      boolean saved =
          version == DEFAULTS.version()
              ? store.create(staff.tenantId(), rules)
              : store.replace(staff.tenantId(), version, rules);
      if (!saved) {
        throw Refused.stale();
      }
      // They decide what readers owe, so who changed them is kept.
      audit.byPerson(
          "library.loan-rules.changed",
          staff.accountId(),
          staff.tenantId(),
          "tenant",
          staff.tenantId(),
          null);
      return store.find(staff.tenantId()).orElseThrow();
    });
  }
}

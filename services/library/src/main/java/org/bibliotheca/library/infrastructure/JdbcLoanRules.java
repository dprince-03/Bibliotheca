package org.bibliotheca.library.infrastructure;

import java.sql.Types;
import java.util.Optional;
import java.util.UUID;
import org.bibliotheca.library.application.LoanRulesStore;
import org.bibliotheca.library.domain.LoanRules;
import org.bibliotheca.library.domain.LoanRules.Money;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class JdbcLoanRules implements LoanRulesStore {

  private final JdbcClient jdbc;

  JdbcLoanRules(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public Optional<Versioned> find(UUID tenantId) {
    return jdbc.sql("select * from loan_rules where tenant_id = ?")
        .param(tenantId)
        .query((row, n) -> {
          String currency = row.getString("currency");
          return new Versioned(
              new LoanRules(
                  row.getInt("loan_days"),
                  row.getInt("max_loans"),
                  row.getInt("max_renewals"),
                  row.getInt("collect_days"),
                  row.getBoolean("fines_enabled"),
                  currency == null ? null : new Money(row.getLong("fine_per_day_minor"), currency)),
              row.getInt("version"));
        })
        .optional();
  }

  @Override
  public boolean create(UUID tenantId, LoanRules rules) {
    return bind(
                "insert into loan_rules (tenant_id, loan_days, max_loans, max_renewals,"
                    + " collect_days, fines_enabled, fine_per_day_minor, currency)"
                    + " values (:tenant, :loanDays, :maxLoans, :maxRenewals, :collectDays, :fines,"
                    + " :fine, :currency) on conflict (tenant_id) do nothing",
                tenantId,
                rules)
            .update()
        == 1;
  }

  @Override
  public boolean replace(UUID tenantId, int version, LoanRules rules) {
    return bind(
                "update loan_rules set loan_days = :loanDays, max_loans = :maxLoans,"
                    + " max_renewals = :maxRenewals, collect_days = :collectDays,"
                    + " fines_enabled = :fines, fine_per_day_minor = :fine, currency = :currency,"
                    + " version = version + 1, updated_at = now()"
                    + " where tenant_id = :tenant and version = :version",
                tenantId,
                rules)
            .param("version", version)
            .update()
        == 1;
  }

  private JdbcClient.StatementSpec bind(String sql, UUID tenantId, LoanRules rules) {
    Money fine = rules.finePerDay();
    return jdbc.sql(sql)
        .param("tenant", tenantId)
        .param("loanDays", rules.loanDays())
        .param("maxLoans", rules.maxLoans())
        .param("maxRenewals", rules.maxRenewals())
        .param("collectDays", rules.collectDays())
        .param("fines", rules.finesEnabled())
        .param("fine", fine == null ? null : fine.amountMinor(), Types.BIGINT)
        .param("currency", fine == null ? null : fine.currency(), Types.CHAR);
  }
}

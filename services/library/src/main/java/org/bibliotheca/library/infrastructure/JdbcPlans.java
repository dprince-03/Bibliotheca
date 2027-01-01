package org.bibliotheca.library.infrastructure;

import java.util.Optional;
import java.util.UUID;
import org.bibliotheca.library.application.PlanStore;
import org.bibliotheca.library.domain.Plan;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class JdbcPlans implements PlanStore {

  private final JdbcClient jdbc;

  JdbcPlans(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public Optional<Current> find(UUID tenantId) {
    return jdbc.sql("select plan, status, period_end_at from platform_plans where tenant_id = ?")
        .param(tenantId)
        .query((row, n) ->
            new Current(
                Plan.parse(row.getString("plan")),
                row.getString("status"),
                JdbcApplications.instant(row, "period_end_at")))
        .optional();
  }

  @Override
  public boolean activate(UUID tenantId, Plan plan) {
    return jdbc.sql(
                "insert into platform_plans as p (tenant_id, plan, status) values (?, ?, 'active')"
                    + " on conflict (tenant_id) do update set plan = excluded.plan,"
                    + " status = 'active', period_end_at = null, updated_at = now()"
                    + " where p.plan <> excluded.plan or p.status <> 'active'")
            .param(tenantId)
            .param(plan.code())
            .update()
        == 1;
  }
}

package org.bibliotheca.library;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;
import org.bibliotheca.platform.caller.Caller;
import org.bibliotheca.platform.caller.CallerContext;
import org.bibliotheca.platform.ids.Ids;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

/** The database itself keeps tenants apart, whatever a query forgets to ask for. */
class RowLevelSecurityTest extends IntegrationTest {

  @Autowired JdbcTemplate jdbc;
  @Autowired TransactionTemplate transactions;

  private int count(Caller caller, String table) {
    return CallerContext.callAs(
        caller,
        () ->
            transactions.execute(
                s -> jdbc.queryForObject("select count(*) from " + table, Integer.class)));
  }

  @Test
  void theServiceIsNotASuperuser() {
    assertThat(
            jdbc.queryForObject(
                "select rolsuper or rolbypassrls from pg_roles where rolname = current_user",
                Boolean.class))
        .isFalse();
  }

  @Test
  void everyTenantTableIsProtected() {
    assertThat(
            jdbc.queryForList(
                "select c.relname from pg_class c join pg_attribute a on a.attrelid = c.oid"
                    + " where c.relkind = 'r' and a.attname = 'tenant_id'"
                    + " and c.relnamespace = 'public'::regnamespace"
                    + " and not (c.relrowsecurity and c.relforcerowsecurity)",
                String.class))
        .isEmpty();
  }

  @Test
  void aTenantSeesOnlyItselfAndNobodySeesNothing() {
    UUID tenant = approved("library", "Mine", branch("A", 6.5, 3.3), branch("B", 6.6, 3.3));
    approved("library", "Other", branch("C", 6.5, 3.3));
    Caller staff = Caller.account(Ids.newId(), tenant);
    assertThat(count(staff, "tenants")).isEqualTo(1);
    assertThat(count(staff, "branches")).isEqualTo(2);
    for (String table :
        List.of(
            "tenants",
            "applications",
            "branches",
            "application_documents",
            "application_decisions",
            "staff_invitations",
            "loan_rules",
            "platform_plans")) {
      assertThat(count(Caller.account(Ids.newId(), null), table)).as(table).isZero();
      assertThat(count(Caller.system(null), table)).as(table).isZero();
    }
  }
}

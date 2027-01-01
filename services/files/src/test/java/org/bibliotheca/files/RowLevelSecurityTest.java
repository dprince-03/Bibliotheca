package org.bibliotheca.files;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.bibliotheca.platform.caller.Caller;
import org.bibliotheca.platform.caller.CallerContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

/** The database itself keeps people's files apart, whatever a query forgets to ask for. */
class RowLevelSecurityTest extends IntegrationTest {

  @Autowired JdbcTemplate jdbc;
  @Autowired TransactionTemplate transactions;

  private int count(Caller caller) {
    return CallerContext.callAs(
        caller,
        () ->
            transactions.execute(
                s -> jdbc.queryForObject("select count(*) from files", Integer.class)));
  }

  @Test
  void aPersonSeesTheirOwnAndNobodySeesNothing() {
    UUID tenant = UUID.randomUUID();
    Person ada = Person.staff(tenant, "manager");
    ticket(ada, 5);
    ticket(Person.staff(tenant, "manager"), 5);
    assertThat(count(Caller.account(ada.account(), tenant))).isEqualTo(1);
    assertThat(count(Caller.account(UUID.randomUUID(), tenant))).isZero();
    assertThat(count(Caller.system(null))).isZero();
    assertThat(
            jdbc.queryForObject(
                "select rolsuper or rolbypassrls from pg_roles where rolname = current_user",
                Boolean.class))
        .isFalse();
  }
}

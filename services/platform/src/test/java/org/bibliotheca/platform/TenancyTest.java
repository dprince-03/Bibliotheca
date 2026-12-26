package org.bibliotheca.platform;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;
import org.bibliotheca.platform.caller.Caller;
import org.bibliotheca.platform.caller.CallerContext;
import org.bibliotheca.platform.ids.Ids;
import org.bibliotheca.platform.tenancy.TenantTransactionManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** Row-level security sees only the caller's tenant (docs/DATA_MODEL.md). */
class TenancyTest extends IntegrationTest {

  @Autowired JdbcTemplate jdbc;
  @Autowired TransactionTemplate transactions;
  @Autowired PlatformTransactionManager transactionManager;

  private final UUID libraryA = Ids.newId();
  private final UUID libraryB = Ids.newId();

  @Test
  void usesTheTenantTransactionManager() {
    assertThat(transactionManager).isInstanceOf(TenantTransactionManager.class);
  }

  @Test
  void aTenantSeesOnlyItsOwnRows() {
    insertAs(libraryA, libraryA, "A's note");

    assertThat(countAs(Caller.system(libraryA))).isEqualTo(1);
    assertThat(countAs(Caller.system(libraryB))).isZero();
    assertThat(countAs(Caller.account(Ids.newId(), null))).isZero(); // a reader token
  }

  @Test
  void noCallerSeesNothing() {
    insertAs(libraryA, libraryA, "A's note");
    assertThat(countWithNoCaller()).isZero();
  }

  /** Also proves the settings end with each transaction: pooled connections are reused. */
  @Test
  void workOutsideATransactionSeesNothing() {
    insertAs(libraryA, libraryA, "A's note");
    assertThat(CallerContext.callAs(Caller.system(libraryA), this::count)).isZero();
  }

  @Test
  void aTenantCannotWriteAnotherTenantsRow() {
    assertThatThrownBy(() -> insertAs(libraryB, libraryA, "B pretending to be A"))
        .hasMessageContaining("row-level security");
  }

  @Test
  void aLaterTransactionWithNoCallerSeesNothing() {
    insertAs(libraryA, libraryA, "A's note");
    countAs(Caller.system(libraryA));
    assertThat(countWithNoCaller()).isZero();
  }

  private void insertAs(UUID callerTenant, UUID rowTenant, String body) {
    CallerContext.runAs(
        Caller.system(callerTenant),
        () ->
            transactions.executeWithoutResult(s ->
                jdbc.update(
                    "insert into notes (id, tenant_id, body) values (?, ?, ?)",
                    Ids.newId(),
                    rowTenant,
                    body)));
  }

  private Integer countAs(Caller caller) {
    return CallerContext.callAs(caller, () -> transactions.execute(s -> count()));
  }

  private Integer countWithNoCaller() {
    return transactions.execute(s -> count());
  }

  private Integer count() {
    return jdbc.queryForObject(
        "select count(*) from notes where tenant_id in (?, ?)", Integer.class, libraryA, libraryB);
  }
}

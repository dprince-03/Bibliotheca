package org.bibliotheca.platform.testing;

import java.util.List;
import java.util.UUID;
import org.bibliotheca.platform.caller.Caller;
import org.bibliotheca.platform.caller.CallerContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** A running service that keeps its data in PostgreSQL, where it is an ordinary role. */
public abstract class ServiceTest extends RunningService {

  private static final PostgreSQLContainer POSTGRES =
      new PostgreSQLContainer("postgres:18-alpine").withInitScript("testing/app-role.sql");

  static {
    POSTGRES.start();
  }

  @DynamicPropertySource
  static void database(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
    registry.add("spring.datasource.username", () -> "app_user");
    registry.add("spring.datasource.password", () -> "app_password");
  }

  @Autowired protected JdbcTemplate jdbc;
  @Autowired protected TransactionTemplate transactions;

  /** What every service with a database must have: fails with what is wrong. */
  protected void checkDatabaseProtection() {
    Boolean powerful =
        jdbc.queryForObject(
            "select rolsuper or rolbypassrls from pg_roles where rolname = current_user",
            Boolean.class);
    if (!Boolean.FALSE.equals(powerful)) {
      throw new AssertionError("the service's role skips row-level security");
    }
    List<String> open =
        jdbc.queryForList(
            "select distinct c.relname::text from pg_class c"
                + " join pg_attribute a on a.attrelid = c.oid"
                + " where c.relkind in ('r', 'p') and a.attname = 'tenant_id'"
                + " and c.relnamespace = 'public'::regnamespace"
                + " and not (c.relrowsecurity and c.relforcerowsecurity)",
            String.class);
    if (!open.isEmpty()) {
      throw new AssertionError("no row-level security on " + open);
    }
  }

  /** How many rows of a table a caller sees, with row-level security. */
  protected int visible(Caller caller, String table) {
    Integer rows =
        CallerContext.callAs(
            caller,
            () ->
                transactions.execute(
                    status -> jdbc.queryForObject("select count(*) from " + table, Integer.class)));
    return rows == null ? 0 : rows;
  }

  protected int visibleTo(UUID tenant, String table) {
    return visible(Caller.system(tenant), table);
  }
}

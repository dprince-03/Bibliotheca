package org.bibliotheca.platform.tenancy;

import java.util.regex.Pattern;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * What a transaction may see beyond its caller's own tenant and account, by name. The service's
 * row-level security policies read {@code app.scope} and decide what each name opens. It ends with
 * the transaction.
 */
public final class Scope {

  private static final Pattern NAME = Pattern.compile("[a-z]+(-[a-z]+)*");

  private final JdbcTemplate jdbc;

  public Scope(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  /** Call inside the transaction. */
  public void open(String name) {
    if (!NAME.matcher(name).matches()) {
      throw new IllegalArgumentException("not a scope's name");
    }
    if (!TransactionSynchronizationManager.isActualTransactionActive()) {
      throw new IllegalStateException("A scope lasts for one transaction, and there is none");
    }
    jdbc.queryForObject("select set_config('app.scope', ?, true)", String.class, name);
  }
}

package org.bibliotheca.books.infrastructure;

import org.bibliotheca.books.application.Scopes;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Component
class JdbcScopes implements Scopes {

  private final JdbcClient jdbc;

  JdbcScopes(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public void publicPages() {
    set("public");
  }

  @Override
  public void services() {
    set("service");
  }

  private void set(String scope) {
    if (!TransactionSynchronizationManager.isActualTransactionActive()) {
      throw new IllegalStateException("A scope lasts for one transaction, and there is none");
    }
    jdbc.sql("select set_config('app.scope', ?, true)").param(scope).query().singleValue();
  }
}

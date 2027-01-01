package org.bibliotheca.library.infrastructure;

import java.util.HexFormat;
import java.util.UUID;
import org.bibliotheca.library.application.Scopes;
import org.bibliotheca.platform.tenancy.TenantTransactionManager;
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
  public void review() {
    set("app.scope", "review");
  }

  @Override
  public void publicPages() {
    set("app.scope", "public");
  }

  @Override
  public void account(UUID accountId) {
    set(TenantTransactionManager.ACCOUNT_SETTING, accountId.toString());
  }

  @Override
  public void tenant(UUID tenantId) {
    set(TenantTransactionManager.TENANT_SETTING, tenantId.toString());
  }

  @Override
  public void invitation(byte[] tokenHash) {
    set("app.invitation", HexFormat.of().formatHex(tokenHash));
  }

  @Override
  public void sweep() {
    set("app.scope", "sweep");
  }

  private void set(String setting, String value) {
    if (!TransactionSynchronizationManager.isActualTransactionActive()) {
      throw new IllegalStateException("A scope lasts for one transaction, and there is none");
    }
    jdbc.sql("select set_config(?, ?, true)").param(setting).param(value).query().singleValue();
  }
}

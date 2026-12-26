package org.bibliotheca.platform.tenancy;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.UUID;
import javax.sql.DataSource;
import org.bibliotheca.platform.caller.Caller;
import org.bibliotheca.platform.caller.CallerContext;
import org.springframework.jdbc.support.JdbcTransactionManager;
import org.springframework.transaction.TransactionDefinition;

/**
 * Starts every transaction with the caller's tenant and account set for PostgreSQL row-level
 * security (docs/DATA_MODEL.md). The settings end with the transaction, so a pooled connection
 * never carries them to the next caller.
 *
 * <p>Work outside a transaction sets nothing, so row-level security shows it no rows.
 */
public class TenantTransactionManager extends JdbcTransactionManager {

  public static final String TENANT_SETTING = "app.tenant_id";
  public static final String ACCOUNT_SETTING = "app.account_id";

  public TenantTransactionManager(DataSource dataSource) {
    super(dataSource);
  }

  @Override
  protected void prepareTransactionalConnection(Connection con, TransactionDefinition definition)
      throws SQLException {
    super.prepareTransactionalConnection(con, definition);
    Caller caller = CallerContext.current().orElse(null);
    String tenant = caller == null ? "" : caller.tenantId().map(UUID::toString).orElse("");
    String account = caller == null ? "" : caller.accountId().map(UUID::toString).orElse("");
    try (PreparedStatement set =
        con.prepareStatement("select set_config(?, ?, true), set_config(?, ?, true)")) {
      set.setString(1, TENANT_SETTING);
      set.setString(2, tenant);
      set.setString(3, ACCOUNT_SETTING);
      set.setString(4, account);
      set.execute();
    }
  }
}

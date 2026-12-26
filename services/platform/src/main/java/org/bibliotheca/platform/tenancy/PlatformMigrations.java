package org.bibliotheca.platform.tenancy;

import javax.sql.DataSource;
import org.flywaydb.core.Flyway;

/**
 * The library's own tables, in {@code db/platform}, with their own history table so their versions
 * never mix with the service's. Runs after the service's migrations.
 */
public final class PlatformMigrations {

  public static final String HISTORY_TABLE = "platform_schema_history";

  private PlatformMigrations() {}

  public static void migrate(DataSource dataSource) {
    Flyway.configure()
        .dataSource(dataSource)
        .table(HISTORY_TABLE)
        .locations("classpath:db/platform")
        // The service's tables are already there: start this history at 0.
        .baselineOnMigrate(true)
        .baselineVersion("0")
        .load()
        .migrate();
  }
}

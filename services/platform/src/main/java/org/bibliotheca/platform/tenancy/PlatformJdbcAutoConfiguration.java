package org.bibliotheca.platform.tenancy;

import javax.sql.DataSource;
import org.bibliotheca.platform.events.ProcessedEvents;
import org.bibliotheca.platform.idempotency.Idempotency;
import org.bibliotheca.platform.outbox.Outbox;
import org.flywaydb.core.Flyway;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnSingleCandidate;
import org.springframework.boot.flyway.autoconfigure.FlywayMigrationInitializer;
import org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration;
import org.springframework.boot.jdbc.autoconfigure.DataSourceTransactionManagerAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.JdbcTransactionManager;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** For PostgreSQL services: row-level security per transaction, the outbox, processed events. */
@AutoConfiguration(
    after = DataSourceAutoConfiguration.class,
    before = DataSourceTransactionManagerAutoConfiguration.class)
@ConditionalOnClass({JdbcTransactionManager.class, JdbcTemplate.class})
@ConditionalOnSingleCandidate(DataSource.class)
public class PlatformJdbcAutoConfiguration {

  @Bean
  @ConditionalOnMissingBean(TransactionManager.class)
  TenantTransactionManager transactionManager(DataSource dataSource) {
    return new TenantTransactionManager(dataSource);
  }

  @Bean
  @ConditionalOnMissingBean
  Scope scope(DataSource dataSource) {
    return new Scope(new JdbcTemplate(dataSource));
  }

  /** The library's tables need Flyway, which every PostgreSQL service has. */
  @Configuration(proxyBeanMethods = false)
  @ConditionalOnClass({Flyway.class, FlywayMigrationInitializer.class})
  static class Tables {

    /** Created once the library's migrations have run, after the service's own. */
    @Bean
    PlatformSchema platformSchema(
        DataSource dataSource, ObjectProvider<FlywayMigrationInitializer> serviceMigrations) {
      serviceMigrations.getIfAvailable(); // the service's migrations first: see PlatformMigrations
      PlatformMigrations.migrate(dataSource);
      return new PlatformSchema();
    }

    @Bean
    @ConditionalOnMissingBean
    Outbox outbox(DataSource dataSource, PlatformSchema schema) {
      return new Outbox(new JdbcTemplate(dataSource));
    }

    @Bean
    @ConditionalOnMissingBean
    ProcessedEvents processedEvents(
        DataSource dataSource, PlatformTransactionManager transactions, PlatformSchema schema) {
      return new ProcessedEvents(
          new JdbcTemplate(dataSource), new TransactionTemplate(transactions));
    }

    @Bean
    @ConditionalOnMissingBean
    Idempotency idempotency(DataSource dataSource, PlatformSchema schema) {
      return new Idempotency(new JdbcTemplate(dataSource));
    }

    @Bean
    @ConditionalOnMissingBean
    PlatformJanitor platformJanitor(DataSource dataSource, PlatformSchema schema) {
      return new PlatformJanitor(new JdbcTemplate(dataSource));
    }
  }
}

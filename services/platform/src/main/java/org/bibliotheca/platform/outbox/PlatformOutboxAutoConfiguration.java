package org.bibliotheca.platform.outbox;

import java.util.Map;
import javax.sql.DataSource;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.bibliotheca.platform.tenancy.PlatformJdbcAutoConfiguration;
import org.bibliotheca.platform.tenancy.PlatformSchema;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.kafka.autoconfigure.KafkaAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * The relay, in services with both PostgreSQL and Kafka. It has its own producer, so the service's
 * Kafka settings for other uses don't change how events are sent.
 */
@AutoConfiguration(after = {KafkaAutoConfiguration.class, PlatformJdbcAutoConfiguration.class})
@ConditionalOnClass({KafkaTemplate.class, JdbcTemplate.class})
@ConditionalOnBean({ProducerFactory.class, PlatformSchema.class})
@ConditionalOnProperty(prefix = "bibliotheca.outbox", name = "enabled", matchIfMissing = true)
@EnableConfigurationProperties(OutboxProperties.class)
public class PlatformOutboxAutoConfiguration {

  @Bean
  @ConditionalOnMissingBean
  OutboxRelay outboxRelay(
      DataSource dataSource,
      PlatformTransactionManager transactions,
      ProducerFactory<?, ?> serviceProducers,
      OutboxProperties properties) {
    @SuppressWarnings("unchecked")
    ProducerFactory<String, byte[]> producers =
        (ProducerFactory<String, byte[]>)
            serviceProducers.copyWithConfigurationOverride(
                Map.of(
                    ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG,
                    StringSerializer.class,
                    ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG,
                    ByteArraySerializer.class,
                    ProducerConfig.ACKS_CONFIG,
                    "all",
                    ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG,
                    true));
    KafkaTemplate<String, byte[]> template = new KafkaTemplate<>(producers);
    return new OutboxRelay(
        new JdbcTemplate(dataSource), new TransactionTemplate(transactions), template, properties);
  }
}

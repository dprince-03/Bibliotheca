package org.bibliotheca.platform.outbox;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param enabled turn the outbox off in a service that publishes nothing
 * @param pollInterval how often the relay looks for new events
 * @param batchSize the most events sent in one transaction
 */
@ConfigurationProperties("bibliotheca.outbox")
public record OutboxProperties(Boolean enabled, Duration pollInterval, Integer batchSize) {

  public OutboxProperties {
    enabled = enabled == null || enabled;
    pollInterval = pollInterval == null ? Duration.ofMillis(500) : pollInterval;
    batchSize = batchSize == null ? 100 : batchSize;
  }
}

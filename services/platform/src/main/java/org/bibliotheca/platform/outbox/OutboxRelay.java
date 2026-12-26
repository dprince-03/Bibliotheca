package org.bibliotheca.platform.outbox;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.SmartLifecycle;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Sends committed outbox rows to Kafka in the order they were written, then marks them sent.
 *
 * <p>Only one replica relays at a time (a PostgreSQL advisory lock), so events for one key never
 * overtake each other. If sending fails, the batch is tried again; listeners skip the repeats.
 */
public final class OutboxRelay implements SmartLifecycle {

  private static final Logger log = LoggerFactory.getLogger(OutboxRelay.class);

  /** Any fixed number: each service has its own database, so services never compete for it. */
  private static final long LOCK_KEY = 7_305_118_211L;

  private final JdbcTemplate jdbc;
  private final TransactionTemplate transactions;
  private final KafkaTemplate<String, byte[]> kafka;
  private final OutboxProperties properties;
  private ScheduledExecutorService executor;

  public OutboxRelay(
      JdbcTemplate jdbc,
      TransactionTemplate transactions,
      KafkaTemplate<String, byte[]> kafka,
      OutboxProperties properties) {
    this.jdbc = jdbc;
    this.transactions = transactions;
    this.kafka = kafka;
    this.properties = properties;
  }

  /**
   * Sends one batch.
   *
   * @return how many events were sent; 0 if another replica holds the lock
   */
  public int relayOnce() {
    Integer sent =
        transactions.execute(status -> {
          Boolean locked =
              jdbc.queryForObject("select pg_try_advisory_xact_lock(?)", Boolean.class, LOCK_KEY);
          if (!Boolean.TRUE.equals(locked)) {
            return 0;
          }
          List<Row> rows =
              jdbc.query(
                  "select seq, topic, message_key, payload from platform_outbox"
                      + " where sent_at is null order by seq limit ?",
                  (rs, i) ->
                      new Row(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getBytes(4)),
                  properties.batchSize());
          if (rows.isEmpty()) {
            return 0;
          }
          List<CompletableFuture<?>> sends = new ArrayList<>();
          for (Row row : rows) {
            sends.add(kafka.send(new ProducerRecord<>(row.topic(), row.key(), row.payload())));
          }
          CompletableFuture.allOf(sends.toArray(CompletableFuture[]::new))
              .orTimeout(30, TimeUnit.SECONDS)
              .join();
          jdbc.batchUpdate(
              "update platform_outbox set sent_at = now() where seq = ?",
              rows.stream().map(row -> new Object[] {row.seq()}).toList());
          return rows.size();
        });
    return sent == null ? 0 : sent;
  }

  private void relayUntilEmpty() {
    try {
      while (relayOnce() == properties.batchSize()) {
        // a full batch: there may be more waiting
      }
    } catch (RuntimeException e) {
      // Retried on the next tick. The class only: messages can quote personal data.
      log.warn("Outbox relay failed, will retry: {}", e.getClass().getName());
    }
  }

  @Override
  public void start() {
    executor =
        Executors.newSingleThreadScheduledExecutor(
            runnable -> Thread.ofPlatform().name("outbox-relay").daemon().unstarted(runnable));
    long interval = properties.pollInterval().toMillis();
    executor.scheduleWithFixedDelay(
        this::relayUntilEmpty, interval, interval, TimeUnit.MILLISECONDS);
  }

  @Override
  public void stop() {
    if (executor != null) {
      executor.shutdown();
      try {
        executor.awaitTermination(10, TimeUnit.SECONDS);
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
      }
      executor = null;
    }
  }

  @Override
  public boolean isRunning() {
    return executor != null;
  }

  private record Row(long seq, String topic, String key, byte[] payload) {}
}

package org.bibliotheca.platform.outbox;

import java.util.regex.Pattern;
import org.bibliotheca.platform.events.EventEnvelope;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Publishes events through the outbox (docs/EVENTS_AND_JOBS.md, rule 3): the event is written in
 * the same transaction as the change, and {@link OutboxRelay} sends it to Kafka afterwards. An
 * event is never sent for a change that rolled back, and never lost for one that committed.
 */
public final class Outbox {

  /** {@code service.thing.happened.v1}. */
  private static final Pattern TOPIC = Pattern.compile("[a-z]+(\\.[a-z][a-z-]*)+\\.v[1-9][0-9]*");

  private final JdbcTemplate jdbc;

  public Outbox(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  /**
   * @param topic the event name, such as {@code auth.account.registered.v1}
   * @param key the aggregate ID, so one aggregate's events stay in order (rule 5)
   * @param message the Protobuf message, with its envelope in field 1
   * @throws IllegalStateException outside a transaction
   */
  public void add(String topic, String key, byte[] message) {
    if (!TransactionSynchronizationManager.isActualTransactionActive()) {
      throw new IllegalStateException(
          "Outbox.add must run inside the transaction that makes the change");
    }
    if (topic == null || !TOPIC.matcher(topic).matches()) {
      throw new IllegalArgumentException(
          "topic must look like service.thing.happened.v1: " + topic);
    }
    if (key == null || key.isBlank()) {
      throw new IllegalArgumentException("key must be the aggregate ID");
    }
    EventEnvelope envelope = EventEnvelope.read(message);
    jdbc.update(
        "insert into platform_outbox (event_id, topic, message_key, payload) values (?, ?, ?, ?)",
        envelope.eventId(),
        topic,
        key,
        message);
  }
}

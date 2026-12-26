package org.bibliotheca.platform;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.ByteArrayDeserializer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.bibliotheca.platform.ids.Ids;
import org.bibliotheca.platform.outbox.Outbox;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

/** Events leave only for committed changes, in order (docs/EVENTS_AND_JOBS.md). */
class OutboxTest extends IntegrationTest {

  @Autowired Outbox outbox;
  @Autowired TransactionTemplate transactions;
  @Autowired JdbcTemplate jdbc;

  @Test
  void aCommittedEventIsSentInOrder() {
    String topic = topic();
    List<byte[]> messages = new ArrayList<>();
    for (int i = 0; i < 30; i++) {
      messages.add(TestMessages.event(Ids.newId(), null));
    }
    transactions.executeWithoutResult(s -> messages.forEach(m -> outbox.add(topic, "loan-1", m)));

    List<ConsumerRecord<String, byte[]>> received = consume(topic, messages.size());

    assertThat(received).extracting(ConsumerRecord::key).containsOnly("loan-1");
    assertThat(received).extracting(ConsumerRecord::value).containsExactlyElementsOf(messages);
    Integer unsent =
        jdbc.queryForObject(
            "select count(*) from platform_outbox where topic = ? and sent_at is null",
            Integer.class,
            topic);
    assertThat(unsent).isZero();
  }

  @Test
  void aRolledBackEventIsNeverSent() {
    String topic = topic();
    UUID eventId = Ids.newId();
    try {
      transactions.executeWithoutResult(s -> {
        outbox.add(topic, "loan-1", TestMessages.event(eventId, null));
        throw new IllegalStateException("the change failed");
      });
    } catch (IllegalStateException expected) {
      // the change and its event roll back together
    }
    Integer rows =
        jdbc.queryForObject(
            "select count(*) from platform_outbox where event_id = ?", Integer.class, eventId);
    assertThat(rows).isZero();
  }

  @Test
  void refusesToWriteOutsideATransaction() {
    assertThatThrownBy(() -> outbox.add(topic(), "loan-1", TestMessages.event(Ids.newId(), null)))
        .isInstanceOf(IllegalStateException.class);
  }

  @Test
  void refusesBadTopicsKeysAndMessages() {
    transactions.executeWithoutResult(s -> {
      byte[] message = TestMessages.event(Ids.newId(), null);
      assertThatThrownBy(() -> outbox.add("LoanStarted", "loan-1", message))
          .isInstanceOf(IllegalArgumentException.class);
      assertThatThrownBy(() -> outbox.add("borrow.loan.started", "loan-1", message))
          .isInstanceOf(IllegalArgumentException.class);
      assertThatThrownBy(() -> outbox.add(topic(), " ", message))
          .isInstanceOf(IllegalArgumentException.class);
      assertThatThrownBy(() -> outbox.add(topic(), "loan-1", new byte[] {0x12, 0x01, 0x41}))
          .isInstanceOf(IllegalArgumentException.class);
    });
  }

  /** A new topic per test, in the event naming pattern: letters only, no digits. */
  private static String topic() {
    StringBuilder name = new StringBuilder();
    for (char c : Ids.newId().toString().substring(24).toCharArray()) {
      name.append((char) ('a' + Character.digit(c, 16)));
    }
    return "test.loan-" + name + ".started.v1";
  }

  private static List<ConsumerRecord<String, byte[]>> consume(String topic, int count) {
    Map<String, Object> config =
        Map.of(
            ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG,
            KAFKA.getBootstrapServers(),
            ConsumerConfig.GROUP_ID_CONFIG,
            "test-" + UUID.randomUUID(),
            ConsumerConfig.AUTO_OFFSET_RESET_CONFIG,
            "earliest");
    List<ConsumerRecord<String, byte[]>> records = new ArrayList<>();
    try (KafkaConsumer<String, byte[]> consumer =
        new KafkaConsumer<>(config, new StringDeserializer(), new ByteArrayDeserializer())) {
      consumer.subscribe(List.of(topic));
      long deadline = System.currentTimeMillis() + 30_000;
      while (records.size() < count && System.currentTimeMillis() < deadline) {
        consumer.poll(Duration.ofMillis(500)).forEach(records::add);
      }
    }
    return records;
  }
}

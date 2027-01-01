package org.bibliotheca.email;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import bibliotheca.common.v1.EnvelopeOuterClass.Envelope;
import bibliotheca.email.v1.Events.DeliveryFailed;
import bibliotheca.email.v1.Jobs.SendRequested;
import bibliotheca.users.v1.Events.AccountDeleted;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.ByteArrayDeserializer;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.bibliotheca.email.application.Deliveries;
import org.bibliotheca.platform.ids.Ids;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import tools.jackson.databind.JsonNode;

/** From a job on the queue to an email at the mail server. */
@ExtendWith(OutputCaptureExtension.class)
class SendingTest extends IntegrationTest {

  private static final String URGENT = "email.send.requested.v1.urgent";
  private static final String BULK = "email.send.requested.v1.bulk";
  private static final String LINK = "https://app.test/verify-email#token=secret&x=1";

  @Autowired RabbitTemplate rabbit;
  @Autowired JdbcTemplate jdbc;
  @Autowired Deliveries deliveries;

  private final UUID id = Ids.newId();
  private final UUID account = Ids.newId();
  private final String address = "reader-" + account + "@example.com";

  @AfterEach
  void mailServerWorksAgain() throws Exception {
    refuseAddresses(0);
  }

  @Test
  void sendsTheWordsWithTheLink() throws Exception {
    queue(URGENT, job("verify_email", LINK));

    JsonNode mail = mail(arrived().get("ID").asString());
    assertThat(mail.get("Subject").asString()).isEqualTo("Confirm your email address");
    assertThat(mail.get("From").get("Address").asString()).isEqualTo("no-reply@bibliotheca.test");
    assertThat(mail.get("Text").asString()).contains(LINK).contains("24 hours");
    assertThat(mail.get("HTML").asString())
        .contains("<html lang=\"en\">")
        .contains("href=\"https://app.test/verify-email#token=secret&amp;x=1\"");
    assertThat(headers(mail.get("ID").asString()).get("Resend-Idempotency-Key").get(0).asString())
        .as("so the provider can tell a repeat")
        .isEqualTo(id.toString());
    await().untilAsserted(() -> assertThat(row()).containsEntry("status", "sent"));
    assertThat(row()).containsEntry("attempts", 1).containsEntry("account_id", account);
  }

  @Test
  void aRepeatedJobSendsOneEmail() throws Exception {
    queue(URGENT, job("new_sign_in", null));
    arrived();
    await().untilAsserted(() -> assertThat(row()).containsEntry("status", "sent"));

    queue(URGENT, job("new_sign_in", null));

    await().during(Duration.ofSeconds(1)).until(() -> inbox(address).size() == 1);
  }

  @Test
  void bulkEmailGoesOutToo() throws Exception {
    queue(BULK, job("new_sign_in", null));

    arrived();
  }

  @Test
  void triesAgainWhenTheMailServerIsBusy() throws Exception {
    refuseAddresses(451);
    queue(URGENT, job("password_changed", null));
    await()
        .untilAsserted(
            () -> assertThat(row()).containsEntry("reason_code", "PROVIDER_UNAVAILABLE"));

    refuseAddresses(0);

    arrived();
    await().untilAsserted(() -> assertThat(row()).containsEntry("status", "sent"));
    assertThat((Integer) row().get("attempts")).isGreaterThan(1);
  }

  @Test
  void givesUpAfterTheLastTryAndKeepsTheJobForStaff() throws Exception {
    refuseAddresses(451);
    queue(URGENT, job("password_changed", null));

    Message dead = rabbit.receive(URGENT + ".dlq", 20_000);
    assertThat(dead).isNotNull();
    assertThat(dead.getMessageProperties().<String>getHeader("x-reason"))
        .isEqualTo("PROVIDER_UNAVAILABLE");
    assertThat(row()).containsEntry("status", "failed").containsEntry("attempts", 3);
    assertThat(failedEvent().getReasonCode()).isEqualTo("PROVIDER_UNAVAILABLE");

    // Staff fix the cause and move the job back (docs/runbooks/dead-letter-queue.md).
    refuseAddresses(0);
    rabbit.send("", URGENT, dead);
    arrived();
  }

  @Test
  void dropsAnAddressTheMailServerRefuses(CapturedOutput output) throws Exception {
    refuseAddresses(550);
    queue(URGENT, job("reset_password", LINK));

    DeliveryFailed event = failedEvent();

    assertThat(event.getReasonCode()).isEqualTo("ADDRESS_REFUSED");
    assertThat(event.getAccountId()).isEqualTo(account.toString());
    assertThat(event.getTemplate()).isEqualTo("reset_password");
    assertThat(row()).containsEntry("status", "failed").containsEntry("attempts", 1);
    assertThat(rabbit.receive(URGENT + ".dlq", 500)).as("the address is not kept").isNull();
    assertThat(output).contains(id.toString()).doesNotContain(address).doesNotContain("token=");
  }

  @Test
  void invitesAnAddressWithNoAccount() throws Exception {
    byte[] invitation =
        SendRequested.newBuilder()
            .setEnvelope(
                Envelope.newBuilder().setEventId(id.toString()).setProducer("notification"))
            .setTo(address)
            .setTemplate("staff_invitation")
            .setLanguage("en")
            .setLink(LINK)
            .putValues("tenant_name", "Ikeja Library")
            .putValues("role", "librarian")
            .build()
            .toByteArray();
    queue(URGENT, invitation);

    arrived();
    await()
        .untilAsserted(() ->
            assertThat(row()).containsEntry("status", "sent").containsEntry("account_id", null));
  }

  @Test
  void setsAsideAJobThatMakesNoSense() {
    queue(URGENT, job("newsletter", null));
    assertThat(rabbit.receive(URGENT + ".dlq", 10_000)).isNotNull();

    queue(URGENT, new byte[] {1, 2, 3});
    assertThat(rabbit.receive(URGENT + ".dlq", 10_000)).isNotNull();
  }

  @Test
  void aDeletedPersonsHistoryIsErased() throws Exception {
    queue(URGENT, job("new_sign_in", null));
    await().untilAsserted(() -> assertThat(row()).containsEntry("status", "sent"));
    Properties p = new Properties();
    p.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers());
    try (var producer = new KafkaProducer<>(p, new StringSerializer(), new ByteArraySerializer())) {
      byte[] event =
          AccountDeleted.newBuilder()
              .setEnvelope(Envelope.newBuilder().setEventId(Ids.newId().toString()))
              .setAccountId(account.toString())
              .build()
              .toByteArray();
      producer.send(new ProducerRecord<>("users.account.deleted.v1", event)).get();
    }

    await().atMost(Duration.ofSeconds(30)).untilAsserted(() -> assertThat(row()).isEmpty());
  }

  @Test
  void oldHistoryIsRemoved() {
    queue(URGENT, job("new_sign_in", null));
    await().untilAsserted(() -> assertThat(row()).containsEntry("status", "sent"));
    jdbc.update("update deliveries set created_at = now() - interval '91 days' where id = ?", id);

    deliveries.removeBefore(java.time.Instant.now().minus(Duration.ofDays(90)));

    assertThat(row()).isEmpty();
  }

  private byte[] job(String template, String link) {
    SendRequested.Builder job =
        SendRequested.newBuilder()
            .setEnvelope(
                Envelope.newBuilder().setEventId(id.toString()).setProducer("notification"))
            .setAccountId(account.toString())
            .setTo(address)
            .setTemplate(template)
            .setLanguage("en");
    if (link != null) {
      job.setLink(link);
    }
    return job.build().toByteArray();
  }

  private void queue(String queue, byte[] body) {
    rabbit.send("", queue, MessageBuilder.withBody(body).setMessageId(id.toString()).build());
  }

  private JsonNode arrived() throws Exception {
    await().atMost(Duration.ofSeconds(20)).until(() -> inbox(address).size() > 0);
    JsonNode inbox = inbox(address);
    assertThat(inbox.size()).isEqualTo(1);
    return inbox.get(0);
  }

  private Map<String, Object> row() {
    List<Map<String, Object>> rows = jdbc.queryForList("select * from deliveries where id = ?", id);
    return rows.isEmpty() ? Map.of() : rows.getFirst();
  }

  /** The event about this test's email. */
  private DeliveryFailed failedEvent() throws Exception {
    Properties p = new Properties();
    p.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers());
    p.put(ConsumerConfig.GROUP_ID_CONFIG, "test-" + id);
    p.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
    try (var consumer =
        new KafkaConsumer<>(p, new StringDeserializer(), new ByteArrayDeserializer())) {
      consumer.subscribe(List.of("email.delivery.failed.v1"));
      long end = System.nanoTime() + Duration.ofSeconds(30).toNanos();
      while (System.nanoTime() < end) {
        for (ConsumerRecord<String, byte[]> r : consumer.poll(Duration.ofMillis(200))) {
          if (id.toString().equals(r.key())) {
            return DeliveryFailed.parseFrom(r.value());
          }
        }
      }
    }
    throw new AssertionError("no event");
  }
}

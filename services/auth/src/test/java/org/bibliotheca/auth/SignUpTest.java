package org.bibliotheca.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import bibliotheca.auth.v1.Events.AccountRegistered;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.ByteArrayDeserializer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.bibliotheca.auth.domain.EmailAddress;
import org.bibliotheca.auth.infrastructure.StandInAccountMessages;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

/** Sign-up and email verification (ACC-01), through the API. */
class SignUpTest extends IntegrationTest {

  static final String PASSWORD = "correct horse battery staple";

  @Autowired JdbcTemplate jdbc;
  @Autowired StandInAccountMessages mailbox;

  @AfterEach
  void reset() {
    CLOCK.reset();
    PWNED.down = false;
    PWNED.breached.clear();
  }

  @Test
  void signingUpStoresAHashPublishesTheEventAndSendsALink() throws Exception {
    String email = unique("Reader");

    assertThat(signUp(email, PASSWORD).statusCode()).isEqualTo(202);

    Map<String, Object> row =
        jdbc.queryForMap("select * from credentials where lower(email) = lower(?)", email);
    UUID account = (UUID) row.get("account_id");
    assertThat((String) row.get("password_hash")).startsWith("$argon2id$").doesNotContain(PASSWORD);
    assertThat(row.get("email_verified_at")).isNull();
    assertThat(last(email).type()).isEqualTo("verify_email");
    assertThat(last(email).link()).startsWith("https://app.test/verify-email#token=");
    assertThat(registeredEvents(account)).contains(account);
  }

  @Test
  void aTakenAddressGetsTheSameAnswerAndItsOwnerIsTold() throws Exception {
    String email = unique("taken");
    signUp(email, PASSWORD);
    UUID owner = last(email).accountId();

    HttpResponse<String> again = signUp(email.toUpperCase(), "another long password");

    assertThat(again.statusCode()).isEqualTo(202);
    assertThat(again.body()).isEmpty();
    assertThat(
            jdbc.queryForObject(
                "select count(*) from credentials where lower(email) = lower(?)",
                Long.class,
                email))
        .isEqualTo(1);
    assertThat(last(email).type()).isEqualTo("already_registered");
    assertThat(last(email).accountId()).isEqualTo(owner);
  }

  @Test
  void aLinkVerifiesOnce() throws Exception {
    String email = unique("verify");
    signUp(email, PASSWORD);
    String token = token(email);

    assertThat(verify(token).statusCode()).isEqualTo(204);
    assertThat(
            jdbc.queryForObject(
                "select email_verified_at is not null from credentials where lower(email) = lower(?)",
                Boolean.class,
                email))
        .isTrue();

    HttpResponse<String> reused = verify(token);
    assertThat(reused.statusCode()).isEqualTo(400);
    assertThat(reused.body()).contains("VERIFICATION_LINK_INVALID");
  }

  @Test
  void aLinkExpiresAfter24HoursAndANewOneReplacesTheOld() throws Exception {
    String email = unique("expire");
    signUp(email, PASSWORD);
    String first = token(email);

    CLOCK.advance(Duration.ofHours(25));
    assertThat(verify(first).statusCode()).isEqualTo(400);

    assertThat(post("/v1/email-verification-links", json("email", email)).statusCode())
        .isEqualTo(202);
    String second = token(email);
    assertThat(second).isNotEqualTo(first);
    assertThat(verify(first).statusCode()).as("replaced").isEqualTo(400);
    assertThat(verify(second).statusCode()).isEqualTo(204);
  }

  @Test
  void aLinkForAnUnknownAddressSaysNothing() throws Exception {
    String email = unique("nobody");

    assertThat(post("/v1/email-verification-links", json("email", email)).statusCode())
        .isEqualTo(202);
    assertThat(mailbox.last(EmailAddress.parse(email).orElseThrow())).isEmpty();
    assertThat(verify("not-a-token").statusCode()).isEqualTo(400);
  }

  @Test
  void refusesBadAddressesShortPasswordsAndBreachedOnes() throws Exception {
    PWNED.breached.add("password123456");

    assertThat(signUp("not an address", PASSWORD).body()).contains("EMAIL_INVALID");
    assertThat(signUp(unique("short"), "too short").body()).contains("PASSWORD_TOO_SHORT");
    HttpResponse<String> breached = signUp(unique("breached"), "password123456");
    assertThat(breached.statusCode()).isEqualTo(400);
    assertThat(breached.body()).contains("PASSWORD_BREACHED").doesNotContain("password123456");
  }

  @Test
  void signUpGoesOnWhenTheBreachCheckIsDown() throws Exception {
    PWNED.down = true;
    String email = unique("down");

    assertThat(signUp(email, PASSWORD).statusCode()).isEqualTo(202);
    assertThat(last(email).type()).isEqualTo("verify_email");
  }

  @Test
  void theDevMailboxShowsTheLastMessage() throws Exception {
    String email = unique("mailbox");
    signUp(email, PASSWORD);

    HttpResponse<String> response = get("/v1/dev/mailbox?email=" + email);

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(response.body()).contains("verify_email", "#token=");
  }

  private HttpResponse<String> signUp(String email, String password) throws Exception {
    return post("/v1/accounts", "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}");
  }

  private HttpResponse<String> verify(String token) throws Exception {
    return post("/v1/email-verifications", json("token", token));
  }

  private StandInAccountMessages.Sent last(String email) {
    return mailbox.last(EmailAddress.parse(email).orElseThrow()).orElseThrow();
  }

  private String token(String email) {
    String link = last(email).link();
    return link.substring(link.indexOf("#token=") + "#token=".length());
  }

  private static String json(String field, String value) {
    return "{\"" + field + "\":\"" + value + "\"}";
  }

  private static String unique(String name) {
    return name + "." + UUID.randomUUID() + "@example.test";
  }

  /** Account IDs in auth.account.registered.v1, read from the start until one is found. */
  private static List<UUID> registeredEvents(UUID wanted) {
    Properties p = new Properties();
    p.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers());
    p.put(ConsumerConfig.GROUP_ID_CONFIG, "test-" + UUID.randomUUID());
    p.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
    p.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
    p.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, ByteArrayDeserializer.class);
    List<UUID> accounts = new CopyOnWriteArrayList<>();
    try (KafkaConsumer<String, byte[]> consumer = new KafkaConsumer<>(p)) {
      consumer.subscribe(List.of("auth.account.registered.v1"));
      await()
          .atMost(Duration.ofSeconds(30))
          .until(() -> {
            consumer
                .poll(Duration.ofMillis(500))
                .forEach(r -> {
                  try {
                    accounts.add(
                        UUID.fromString(AccountRegistered.parseFrom(r.value()).getAccountId()));
                  } catch (Exception e) {
                    throw new IllegalStateException(e);
                  }
                });
            return accounts.contains(wanted);
          });
    }
    return accounts;
  }
}

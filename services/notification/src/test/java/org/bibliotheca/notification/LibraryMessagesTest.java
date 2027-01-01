package org.bibliotheca.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import bibliotheca.email.v1.Jobs.SendRequested;
import bibliotheca.library.v1.Events.ApplicationDecided;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.UUID;
import org.bibliotheca.platform.ids.Ids;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/** What library tells people: an answer to a registration, and staff invitations. */
class LibraryMessagesTest extends IntegrationTest {

  private static final String QUEUE = "email.send.requested.v1.urgent";
  private static final String PATH = "/v1/internal/invitation-messages";
  private static final String GOOD =
      """
      {"type":"staff_invitation","email":"ada@example.com",
       "link":"https://app.example/accept-invitation#token=s3cret",
       "tenant_name":"Ikeja Library","role":"librarian"}\
      """;

  @Autowired RabbitTemplate rabbit;

  private final UUID account = Ids.newId();
  private final String email = "owner-" + account + "@example.com";

  @AfterEach
  void emptyQueue() {
    while (rabbit.receive(QUEUE, 200) != null) {}
  }

  @Test
  void anAnswerToARegistrationReachesTheInboxAndTheAddressOnce() throws Exception {
    AUTH.verified.put(account, email);
    UUID tenant = Ids.newId();
    for (String decision : new String[] {"needs_information", "approved"}) {
      byte[] event = decided(tenant, decision);
      publish("library.application.decided.v1", tenant.toString(), event);
      publish("library.application.decided.v1", tenant.toString(), event);

      SendRequested job = next();
      assertThat(job.getTemplate()).isEqualTo("application_" + decision);
      assertThat(job.getTo()).isEqualTo(email);
      assertThat(job.getEnvelope().getEventId())
          .as("a repeat of the event is the same email")
          .isEqualTo(ApplicationDecided.parseFrom(event).getEnvelope().getEventId());
      assertThat(next().getEnvelope().getEventId()).isEqualTo(job.getEnvelope().getEventId());
    }
    JsonNode items = json(call("GET", "/v1/inbox", account, null)).get("items");
    assertThat(items).hasSize(2);
    assertThat(items.get(0).get("type").asString()).isEqualTo("application_approved");
    assertThat(items.get(0).get("payload_ids").get("tenant_id").asString())
        .isEqualTo(tenant.toString());
  }

  @Test
  void anUnknownDecisionIsSkipped() {
    publish("library.application.decided.v1", "k", decided(Ids.newId(), "maybe"));
    publish("library.application.decided.v1", "k", new byte[] {1, 2});
    publish("library.application.decided.v1", "k", decided(Ids.newId(), "rejected"));

    await()
        .atMost(Duration.ofSeconds(30))
        .until(() -> json(call("GET", "/v1/inbox", account, null)).get("items").size() == 1);
  }

  @Test
  void anInvitationGoesToAnAddressWithNoAccount() throws Exception {
    assertThat(send("POST", PATH, serviceToken("library"), GOOD).statusCode()).isEqualTo(202);

    SendRequested job = next();
    assertThat(job.getTo()).isEqualTo("ada@example.com");
    assertThat(job.getAccountId()).isEmpty();
    assertThat(job.getTemplate()).isEqualTo("staff_invitation");
    assertThat(job.getLink()).endsWith("#token=s3cret");
    assertThat(job.getValuesMap())
        .containsEntry("tenant_name", "Ikeja Library")
        .containsEntry("role", "librarian")
        .hasSize(2);
  }

  @Test
  void refusesAnInvitationThatMakesNoSense() throws Exception {
    for (String bad :
        new String[] {
          GOOD.replace("staff_invitation", "verify_email"),
          GOOD.replace("ada@example.com", "nobody"),
          GOOD.replace("https://app.example", "javascript:alert(1)//"),
          GOOD.replace("\"librarian\"", "\"library_owner\""),
          GOOD.replace("Ikeja Library", " "),
          GOOD.replace("Ikeja Library", "Ikeja\\nLibrary"),
          GOOD.replace("Ikeja Library", "Ikeja \u202e Library"),
          GOOD.replace("Ikeja Library", "x".repeat(121)),
          "{}"
        }) {
      HttpResponse<String> response = send("POST", PATH, serviceToken("library"), bad);
      assertThat(response.statusCode()).as(bad).isEqualTo(400);
      assertThat(response.body()).doesNotContain("s3cret", "nobody");
    }
    assertThat(rabbit.receive(QUEUE, 300)).isNull();
  }

  @Test
  void onlyLibraryMayInvite() throws Exception {
    assertThat(send("POST", PATH, null, GOOD).statusCode()).isEqualTo(401);
    assertThat(send("POST", PATH, token(account), GOOD).statusCode()).isEqualTo(401);
    assertThat(send("POST", PATH, serviceToken("chat"), GOOD).statusCode()).isEqualTo(401);
    assertThat(send("POST", PATH, serviceToken("auth"), GOOD).statusCode()).isEqualTo(403);
  }

  private byte[] decided(UUID tenant, String decision) {
    return ApplicationDecided.newBuilder()
        .setEnvelope(envelope("library"))
        .setTenantId(tenant.toString())
        .setTenantType("library")
        .setDecision(decision)
        .setOwnerAccountId(account.toString())
        .build()
        .toByteArray();
  }

  private SendRequested next() throws Exception {
    Message message = rabbit.receive(QUEUE, 30_000);
    assertThat(message).isNotNull();
    return SendRequested.parseFrom(message.getBody());
  }

  private static JsonNode json(HttpResponse<String> response) {
    return new ObjectMapper().readTree(response.body());
  }
}

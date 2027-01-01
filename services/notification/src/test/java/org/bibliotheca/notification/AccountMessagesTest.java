package org.bibliotheca.notification;

import static org.assertj.core.api.Assertions.assertThat;

import bibliotheca.email.v1.Jobs.SendRequested;
import java.net.http.HttpResponse;
import java.util.UUID;
import org.bibliotheca.platform.ids.Ids;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import tools.jackson.databind.ObjectMapper;

/** auth hands over a message; the email service finds the job on its urgent queue. */
class AccountMessagesTest extends IntegrationTest {

  private static final String PATH = "/v1/internal/account-messages";
  private static final String LINK = "https://app.test/verify?token=secret";

  @Autowired RabbitTemplate rabbit;

  private final UUID account = Ids.newId();

  @Test
  void queuesTheEmailAsUrgent() throws Exception {
    HttpResponse<String> response =
        send("POST", PATH, serviceToken("auth"), body("verify_email", LINK));

    assertThat(response.statusCode()).isEqualTo(202);
    Message message = rabbit.receive("email.send.requested.v1.urgent", 10_000);
    assertThat(message).isNotNull();
    assertThat(message.getMessageProperties().getReceivedDeliveryMode())
        .isEqualTo(MessageDeliveryMode.PERSISTENT);
    SendRequested job = SendRequested.parseFrom(message.getBody());
    assertThat(job.getEnvelope().getProducer()).isEqualTo("notification");
    assertThat(job.getEnvelope().getEventId())
        .isEqualTo(message.getMessageProperties().getMessageId());
    assertThat(job.getAccountId()).isEqualTo(account.toString());
    assertThat(job.getTo()).isEqualTo("ada@example.com");
    assertThat(job.getTemplate()).isEqualTo("verify_email");
    assertThat(job.getLanguage()).isEqualTo("en");
    assertThat(job.getLink()).isEqualTo(LINK);
    assertThat(rabbit.receive("email.send.requested.v1.bulk")).isNull();
  }

  @Test
  void refusesAMessageThatMakesNoSense() throws Exception {
    String token = serviceToken("auth");
    assertThat(code(send("POST", PATH, token, body("newsletter", null))))
        .isEqualTo("MESSAGE_TYPE_UNKNOWN");
    assertThat(code(send("POST", PATH, token, body("reset_password", null))))
        .isEqualTo("LINK_REQUIRED");
    assertThat(code(send("POST", PATH, token, body("password_changed", LINK))))
        .isEqualTo("LINK_NOT_ALLOWED");
    HttpResponse<String> badAddress =
        send(
            "POST",
            PATH,
            token,
            "{\"account_id\":\""
                + account
                + "\",\"type\":\"password_changed\",\"email\":\"nobody\"}");
    assertThat(code(badAddress)).isEqualTo("VALIDATION_FAILED");
    assertThat(badAddress.body()).as("never the rejected value").doesNotContain("nobody");
  }

  @Test
  void onlyAuthMayCall() throws Exception {
    String body = body("verify_email", LINK);
    assertThat(send("POST", PATH, null, body).statusCode()).isEqualTo(401);
    assertThat(send("POST", PATH, token(account), body).statusCode()).isEqualTo(401);
    assertThat(send("POST", PATH, serviceToken("chat"), body).statusCode()).isEqualTo(401);
    assertThat(send("POST", PATH, serviceToken("library"), body).statusCode()).isEqualTo(403);
  }

  private String body(String type, String link) {
    return "{\"account_id\":\""
        + account
        + "\",\"type\":\""
        + type
        + "\",\"email\":\"ada@example.com\""
        + (link == null ? "" : ",\"link\":\"" + link + "\"")
        + "}";
  }

  private static String code(HttpResponse<String> response) {
    assertThat(response.statusCode()).isEqualTo(400);
    return new ObjectMapper().readTree(response.body()).get("code").asString();
  }
}

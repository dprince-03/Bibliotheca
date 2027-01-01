package org.bibliotheca.notification;

import static org.assertj.core.api.Assertions.assertThat;

import bibliotheca.auth.v1.Events.SessionStarted;
import bibliotheca.email.v1.Jobs.SendRequested;
import java.util.UUID;
import org.bibliotheca.platform.ids.Ids;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;

/** The "new sign-in" email, to the address auth gives (ADR 0023). */
class NewSignInEmailTest extends IntegrationTest {

  private static final String QUEUE = "email.send.requested.v1.urgent";

  @Autowired RabbitTemplate rabbit;

  private final UUID account = Ids.newId();
  private final String email = "reader-" + account + "@example.com";

  @Test
  void goesToTheVerifiedAddressWithTheEventsId() throws Exception {
    AUTH.verified.put(account, email);

    byte[] event = signIn(account);

    SendRequested job = next();
    assertThat(job.getTo()).isEqualTo(email);
    assertThat(job.getTemplate()).isEqualTo("new_sign_in");
    assertThat(job.getAccountId()).isEqualTo(account.toString());
    assertThat(job.hasLink()).isFalse();
    assertThat(job.getEnvelope().getEventId())
        .as("a repeat of the event is the same email")
        .isEqualTo(SessionStarted.parseFrom(event).getEnvelope().getEventId());
  }

  @Test
  void waitsWhileAuthIsDown() throws Exception {
    AUTH.verified.put(account, email);
    AUTH.failuresLeft.set(1);

    signIn(account);

    assertThat(next().getTo()).isEqualTo(email);
  }

  @Test
  void skipsAnUnverifiedAddressAndADeletedAccount() throws Exception {
    AUTH.unverified.put(account, email);
    UUID verified = Ids.newId();
    AUTH.verified.put(verified, "next-" + verified + "@example.com");

    signIn(account);
    signIn(Ids.newId()); // auth has no such account
    signIn(verified);

    assertThat(next().getAccountId()).as("only the last one").isEqualTo(verified.toString());
    assertThat(rabbit.receive(QUEUE, 500)).isNull();
  }

  private static byte[] signIn(UUID account) {
    byte[] event = InboxTest.started(account, Ids.newId());
    publish("auth.session.started.v1", account.toString(), event);
    return event;
  }

  private SendRequested next() throws Exception {
    Message message = rabbit.receive(QUEUE, 30_000);
    assertThat(message).isNotNull();
    return SendRequested.parseFrom(message.getBody());
  }
}

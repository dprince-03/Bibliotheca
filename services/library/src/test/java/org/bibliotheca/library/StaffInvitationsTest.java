package org.bibliotheca.library;

import static org.assertj.core.api.Assertions.assertThat;

import bibliotheca.library.v1.Events.StaffInvitationAccepted;
import com.google.protobuf.InvalidProtocolBufferException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.bibliotheca.library.application.Invitations;
import org.bibliotheca.platform.ids.Ids;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

/** Inviting staff and accepting (ACC-09). */
class StaffInvitationsTest extends IntegrationTest {

  private static final String INVITATIONS = "/v1/staff-invitations";

  @Autowired Invitations invitations;
  @Autowired JdbcTemplate jdbc;

  @AfterEach
  void putBack() {
    CLOCK.reset();
    notificationStatus = 202;
  }

  private Person owner(String name) {
    return Person.staff(approved("library", name, branch("A", 6.5, 3.3)), "library_owner");
  }

  private static String invite(String email, String role) {
    return "{\"email\": \"" + email + "\", \"role\": \"" + role + "\"}";
  }

  /** The token in the message sent to the address last. */
  private static String tokenSentTo(String email) {
    String message =
        MESSAGES.stream().filter(m -> m.contains("\"" + email + "\"")).toList().getLast();
    return message.replaceAll("(?s).*#token=([A-Za-z0-9_-]+)\".*", "$1");
  }

  private Answer accept(Person person, String token) {
    return call("POST", INVITATIONS + "/acceptances", person, "{\"token\": \"" + token + "\"}");
  }

  @Test
  void aLibrarianIsInvitedAndAccepts() {
    Person owner = owner("Invites");
    Answer sent = call("POST", INVITATIONS, owner, invite("Ada@example.org", "librarian"));
    assertThat(sent.status()).isEqualTo(201);
    assertThat(sent.text("email_hint")).isEqualTo("A•••@example.org");
    assertThat(sent.text("status")).isEqualTo("open");
    assertThat(sent.raw().body()).doesNotContain("Ada@");

    String token = tokenSentTo("Ada@example.org");
    assertThat(token).hasSize(43);
    Person ada = Person.reader();
    Answer preview = call("POST", INVITATIONS + "/previews", ada, "{\"token\": \"" + token + "\"}");
    assertThat(preview.status()).isEqualTo(200);
    assertThat(preview.text("tenant_name")).isEqualTo("Invites");
    assertThat(preview.text("role")).isEqualTo("librarian");

    assertThat(accept(ada, token).text("tenant_id")).isEqualTo(owner.tenant().toString());
    assertThat(accept(ada, token).status()).as("a lost reply can be retried").isEqualTo(200);
    assertThat(accept(Person.reader(), token).text("code")).isEqualTo("INVITATION_NOT_VALID");
    assertThat(
            call("GET", INVITATIONS, owner, null)
                .body()
                .path("items")
                .get(0)
                .path("status")
                .asString())
        .isEqualTo("accepted");
    assertThat(
            seen(
                "library.staff-invitation.accepted.v1",
                bytes -> {
                  try {
                    StaffInvitationAccepted e = StaffInvitationAccepted.parseFrom(bytes);
                    return e.getAccountId().equals(ada.account().toString())
                        && e.getTenantId().equals(owner.tenant().toString())
                        && e.getRole().equals("librarian");
                  } catch (InvalidProtocolBufferException ex) {
                    throw new IllegalStateException(ex);
                  }
                }))
        .isTrue();
  }

  @Test
  void onlyOnePersonCanUseALink() throws Exception {
    Person owner = owner("Once");
    call("POST", INVITATIONS, owner, invite("once@example.org", "manager"));
    String token = tokenSentTo("once@example.org");
    assertThat(ApplicationsTest.atOnce(6, i -> accept(Person.reader(), token).status()))
        .containsOnlyOnce(200)
        .containsOnly(200, 404);
  }

  @Test
  void anEarlierLinkStillWorksWhenItsReplacementCannotBeSent() throws Exception {
    Person owner = owner("Resend");
    call("POST", INVITATIONS, owner, invite("resend@example.org", "librarian"));
    String first = tokenSentTo("resend@example.org");
    notificationStatus = 500;
    assertThat(call("POST", INVITATIONS, owner, invite("resend@example.org", "manager")).status())
        .isEqualTo(503);
    notificationStatus = 202;
    Answer accepted = accept(Person.reader(), first);
    assertThat(accepted.status()).isEqualTo(200);
    assertThat(accepted.body().path("role").asString()).isEqualTo("librarian");
  }

  @Test
  void onePersonTappingTwiceIsNotRefused() throws Exception {
    call("POST", INVITATIONS, owner("Twice"), invite("twice@example.org", "manager"));
    String token = tokenSentTo("twice@example.org");
    Person person = Person.reader();
    assertThat(ApplicationsTest.atOnce(6, i -> accept(person, token).status())).containsOnly(200);
  }

  @Test
  void revokedReplacedAndExpiredLinksStop() {
    Person owner = owner("Stops");
    Answer first = call("POST", INVITATIONS, owner, invite("stop@example.org", "librarian"));
    String replaced = tokenSentTo("stop@example.org");
    Answer second = call("POST", INVITATIONS, owner, invite("STOP@example.org", "manager"));
    String revoked = tokenSentTo("STOP@example.org");
    assertThat(accept(Person.reader(), replaced).status()).isEqualTo(404);

    String path = INVITATIONS + "/" + second.text("id");
    assertThat(call("DELETE", path, owner("Other"), null).status()).isEqualTo(404);
    assertThat(call("DELETE", path, owner, null).status()).isEqualTo(204);
    assertThat(call("DELETE", path, owner, null).status()).isEqualTo(404);
    assertThat(accept(Person.reader(), revoked).status()).isEqualTo(404);
    assertThat(call("DELETE", INVITATIONS + "/" + first.text("id"), owner, null).status())
        .isEqualTo(404);

    call("POST", INVITATIONS, owner, invite("late@example.org", "librarian"));
    String late = tokenSentTo("late@example.org");
    CLOCK.advance(Duration.ofDays(7).plusMinutes(1));
    assertThat(accept(Person.reader(), late).status()).isEqualTo(404);
    assertThat(
            call("POST", INVITATIONS + "/previews", owner, "{\"token\": \"" + late + "\"}")
                .status())
        .isEqualTo(404);
    for (String bad : List.of("", "x", "'; drop table tenants; --")) {
      assertThat(accept(Person.reader(), bad).status()).isEqualTo(404);
    }
    assertThat(call("POST", INVITATIONS + "/acceptances", Person.reader(), "{}").status())
        .isEqualTo(404);
  }

  @Test
  void onlyOwnersInviteAndOnlyToRolesOfTheirKind() {
    UUID tenant = approved("library", "Who", branch("A", 6.5, 3.3));
    String body = invite("who@example.org", "librarian");
    for (String role : List.of("manager", "librarian")) {
      assertThat(call("POST", INVITATIONS, Person.staff(tenant, role), body).status())
          .isEqualTo(403);
      assertThat(call("GET", INVITATIONS, Person.staff(tenant, role), null).status())
          .isEqualTo(403);
    }
    Person owner = Person.staff(tenant, "library_owner");
    for (String role : List.of("library_owner", "teacher", "library.review", "")) {
      assertThat(call("POST", INVITATIONS, owner, invite("who@example.org", role)).text("code"))
          .isEqualTo("ROLE_INVALID");
    }
    assertThat(call("POST", INVITATIONS, owner, "{\"email\": \"a@example.org\"}").text("code"))
        .isEqualTo("ROLE_INVALID");
    for (String email :
        List.of("", "a", "a@b", "a@b.org, c@d.org", "a\\nBcc: x@y.org", "<a@b.org>")) {
      Answer answer = call("POST", INVITATIONS, owner, invite(email, "librarian"));
      assertThat(answer.text("code")).as(email).isEqualTo("EMAIL_INVALID");
    }

    Person admin =
        Person.staff(approved("school", "Academy", branch("A", 6.5, 3.3)), "school_admin");
    assertThat(call("POST", INVITATIONS, admin, invite("teach@example.org", "teacher")).status())
        .isEqualTo(201);
    assertThat(accept(Person.reader(), tokenSentTo("teach@example.org")).text("tenant_name"))
        .isEqualTo("Academy");
  }

  @Test
  void anUnverifiedAddressCannotAccept() {
    call("POST", INVITATIONS, owner("Verify"), invite("v@example.org", "librarian"));
    Person person = new Person(Ids.newId(), null, List.of(), false);
    assertThat(accept(person, tokenSentTo("v@example.org")).text("code"))
        .isEqualTo("EMAIL_NOT_VERIFIED");
  }

  @Test
  void nothingIsKeptWhenItCannotBeSent() {
    Person owner = owner("Down");
    notificationStatus = 503;
    Answer answer = call("POST", INVITATIONS, owner, invite("down@example.org", "librarian"));
    assertThat(answer.status()).isEqualTo(503);
    assertThat(answer.text("code")).isEqualTo("INVITATION_NOT_SENT");
    assertThat(call("GET", INVITATIONS, owner, null).body().path("items")).isEmpty();
    assertThat(sentRecords(owner)).as("audit never says it was sent").isZero();
    notificationStatus = 202;
    call("POST", INVITATIONS, owner, invite("down@example.org", "librarian"));
    assertThat(sentRecords(owner)).isEqualTo(1);
  }

  private int sentRecords(Person owner) {
    return (int)
        jdbc
            .queryForList(
                "select payload from platform_outbox where topic = 'audit.action.recorded.v1'"
                    + " and message_key = ?",
                byte[].class,
                owner.tenant().toString())
            .stream()
            .filter(bytes ->
                new String(bytes, StandardCharsets.UTF_8).contains("library.staff-invitation.sent"))
            .count();
  }

  @Test
  void oneAddressGetsFiveADay() {
    Person owner = owner("Flood");
    for (int i = 0; i < 5; i++) {
      assertThat(
              call("POST", INVITATIONS, owner, invite("flood@example.org", "librarian")).status())
          .isEqualTo(201);
    }
    assertThat(
            call("POST", INVITATIONS, owner, invite("Flood@example.org", "librarian")).text("code"))
        .isEqualTo("TOO_MANY_INVITATIONS");
    assertThat(call("POST", INVITATIONS, owner, invite("else@example.org", "librarian")).status())
        .isEqualTo(201);
  }

  @Test
  void oldInvitationsAreRemoved() {
    Person owner = owner("Old");
    call("POST", INVITATIONS, owner, invite("old@example.org", "librarian"));
    CLOCK.advance(Duration.ofDays(36));
    invitations.sweep();
    assertThat(call("GET", INVITATIONS, owner, null).body().path("items")).hasSize(1);
    CLOCK.advance(Duration.ofDays(2));
    invitations.sweep();
    assertThat(call("GET", INVITATIONS, owner, null).body().path("items")).isEmpty();
  }
}

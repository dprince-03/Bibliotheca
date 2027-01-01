package org.bibliotheca.users;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import bibliotheca.audit.v1.Events.ActionRecorded;
import bibliotheca.common.v1.EnvelopeOuterClass.Envelope;
import bibliotheca.library.v1.Events.ApplicationDecided;
import bibliotheca.library.v1.Events.StaffInvitationAccepted;
import bibliotheca.users.v1.Events.RoleGranted;
import bibliotheca.users.v1.Events.RoleRevoked;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import org.bibliotheca.platform.caller.Caller;
import org.bibliotheca.platform.caller.CallerContext;
import org.bibliotheca.platform.ids.Ids;
import org.bibliotheca.users.application.Deletions;
import org.bibliotheca.users.application.StaffRoles;
import org.bibliotheca.users.domain.Roles;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/** Roles in organisations (LIB-07, ACC-09). */
class RolesTest extends IntegrationTest {

  private static final ObjectMapper JSON = new ObjectMapper();

  @Autowired StaffRoles roles;
  @Autowired Deletions deletions;
  @Autowired JdbcTemplate jdbc;
  @Autowired TransactionTemplate transactions;

  @AfterEach
  void realTime() {
    CLOCK.reset();
  }

  private static Envelope.Builder from(UUID tenant) {
    return envelope("library").toBuilder().setTenantId(tenant.toString());
  }

  private static ApplicationDecided decided(UUID tenant, String type, UUID owner, String what) {
    return ApplicationDecided.newBuilder()
        .setEnvelope(from(tenant))
        .setTenantId(tenant.toString())
        .setTenantType(type)
        .setDecision(what)
        .setOwnerAccountId(owner.toString())
        .build();
  }

  private UUID approved(UUID owner) {
    UUID tenant = Ids.newId();
    publish(
        "library.application.decided.v1",
        tenant.toString(),
        decided(tenant, "library", owner, "approved").toByteArray());
    awaitRole(owner, tenant, "library_owner");
    return tenant;
  }

  private static byte[] accepted(UUID tenant, UUID account, String role) {
    return StaffInvitationAccepted.newBuilder()
        .setEnvelope(from(tenant))
        .setTenantId(tenant.toString())
        .setInvitationId(Ids.newId().toString())
        .setAccountId(account.toString())
        .setRole(role)
        .build()
        .toByteArray();
  }

  private void join(UUID tenant, UUID account, String role) {
    publish(
        "library.staff-invitation.accepted.v1", tenant.toString(), accepted(tenant, account, role));
    awaitRole(account, tenant, role);
  }

  private void awaitRole(UUID account, UUID tenant, String role) {
    await().atMost(Duration.ofSeconds(30)).until(() -> grant(account, tenant, role) != null);
  }

  /** The grant's ID as the person sees it, or null. */
  private String grant(UUID account, UUID tenant, String role) throws Exception {
    for (JsonNode g : json(call("GET", "/v1/me/role-grants", account, null)).path("items")) {
      if (g.path("tenant_id").asString().equals(tenant.toString())
          && g.path("role").asString().equals(role)) {
        return g.path("id").asString();
      }
    }
    return null;
  }

  private static JsonNode json(HttpResponse<String> r) {
    return JSON.readTree(r.body());
  }

  private static String give(UUID account, String role) {
    return "{\"account_id\": \"" + account + "\", \"role\": \"" + role + "\"}";
  }

  @Test
  void anApprovedLibrarysOwnerGetsTheirRoleOnce() throws Exception {
    UUID owner = Ids.newId();
    UUID tenant = Ids.newId();
    byte[] event = decided(tenant, "library", owner, "approved").toByteArray();
    publish("library.application.decided.v1", tenant.toString(), event);
    publish("library.application.decided.v1", tenant.toString(), event);
    awaitRole(owner, tenant, "library_owner");
    String id = grant(owner, tenant, "library_owner");
    assertThat(
            seen(
                "users.role.granted.v1",
                b -> {
                  try {
                    RoleGranted e = RoleGranted.parseFrom(b);
                    return e.getGrantId().equals(id)
                        && e.getAccountId().equals(owner.toString())
                        && e.getTenantId().equals(tenant.toString())
                        && e.getEnvelope().getTenantId().equals(tenant.toString())
                        && e.getRole().equals("library_owner");
                  } catch (Exception x) {
                    return false;
                  }
                }))
        .isTrue();
    assertThat(
            seen(
                "audit.action.recorded.v1",
                b -> {
                  try {
                    ActionRecorded e = ActionRecorded.parseFrom(b);
                    return e.getAction().equals("users.role.granted")
                        && e.getTarget().getId().equals(id);
                  } catch (Exception x) {
                    return false;
                  }
                }))
        .isTrue();
    assertThat(
            json(callWith("GET", "/v1/role-grants", token(owner, tenant, "library_owner"), null))
                .path("items"))
        .hasSize(1);
  }

  @Test
  void otherDecisionsAndBadEventsGiveNothing() throws Exception {
    UUID person = Ids.newId();
    UUID tenant = Ids.newId();
    String topic = "library.application.decided.v1";
    publish(topic, "k", decided(tenant, "library", person, "rejected").toByteArray());
    publish(topic, "k", decided(tenant, "shop", person, "approved").toByteArray());
    publish(topic, "k", new byte[] {1, 2, 3});
    // An envelope for one tenant and a body for another, and the platform itself.
    publish(
        topic,
        "k",
        decided(tenant, "library", person, "approved").toBuilder()
            .setEnvelope(from(Ids.newId()))
            .build()
            .toByteArray());
    publish(topic, "k", decided(Roles.PLATFORM, "library", person, "approved").toByteArray());
    String accepted = "library.staff-invitation.accepted.v1";
    publish(accepted, "k", accepted(tenant, person, "library_owner"));
    publish(accepted, "k", accepted(tenant, person, "library.review"));
    UUID after = Ids.newId();
    publish(topic, "k", decided(after, "school", person, "approved").toByteArray());
    UUID last = Ids.newId();
    publish(accepted, "k", accepted(last, person, "teacher"));
    awaitRole(person, after, "school_admin");
    awaitRole(person, last, "teacher");
    assertThat(json(call("GET", "/v1/me/role-grants", person, null)).path("items")).hasSize(2);
  }

  @Test
  void anOwnerRunsTheTeam() throws Exception {
    UUID owner = Ids.newId();
    UUID tenant = approved(owner);
    UUID ada = Ids.newId();
    call("PATCH", "/v1/me", ada, "{\"display_name\": \"Ada\"}");
    join(tenant, ada, "librarian");
    String asOwner = token(owner, tenant, "library_owner");
    String asAda = token(ada, tenant, "librarian");

    HttpResponse<String> raised =
        callWith("POST", "/v1/role-grants", asOwner, give(ada, "manager"));
    assertThat(raised.statusCode()).isEqualTo(201);
    assertThat(json(raised).path("display_name").asString()).isEqualTo("Ada");
    assertThat(
            json(callWith("POST", "/v1/role-grants", asOwner, give(ada, "manager")))
                .path("code")
                .asString())
        .isEqualTo("ROLE_ALREADY_HELD");

    JsonNode page = json(callWith("GET", "/v1/role-grants?limit=2", asOwner, null));
    assertThat(page.path("items")).hasSize(2);
    JsonNode rest =
        json(
            callWith(
                "GET",
                "/v1/role-grants?cursor=" + page.path("next_cursor").asString(),
                asOwner,
                null));
    assertThat(rest.path("items")).hasSize(1);
    assertThat(rest.path("next_cursor").isNull()).isTrue();

    // A librarian neither sees the team nor changes it.
    String owners = grant(owner, tenant, "library_owner");
    assertThat(callWith("GET", "/v1/role-grants", asAda, null).statusCode()).isEqualTo(403);
    assertThat(callWith("POST", "/v1/role-grants", asAda, give(ada, "manager")).statusCode())
        .isEqualTo(403);
    assertThat(callWith("DELETE", "/v1/role-grants/" + owners, asAda, null).statusCode())
        .isEqualTo(403);

    String librarian = grant(ada, tenant, "librarian");
    assertThat(callWith("DELETE", "/v1/role-grants/" + librarian, asOwner, null).statusCode())
        .isEqualTo(204);
    assertThat(callWith("DELETE", "/v1/role-grants/" + librarian, asOwner, null).statusCode())
        .isEqualTo(404);
    assertThat(
            seen(
                "users.role.revoked.v1",
                b -> {
                  try {
                    return RoleRevoked.parseFrom(b).getGrantId().equals(librarian);
                  } catch (Exception x) {
                    return false;
                  }
                }))
        .isTrue();
    // Ada leaves by herself, as a reader, and can be invited back.
    assertThat(
            call("DELETE", "/v1/role-grants/" + grant(ada, tenant, "manager"), ada, null)
                .statusCode())
        .isEqualTo(204);
    join(tenant, ada, "librarian");
  }

  @Test
  void nobodyReachesAnotherOrganisationOrAPlatformRole() throws Exception {
    UUID owner = Ids.newId();
    UUID tenant = approved(owner);
    UUID other = Ids.newId();
    UUID theirs = approved(other);
    String asOther = token(other, theirs, "library_owner");
    String grant = grant(owner, tenant, "library_owner");
    assertThat(callWith("DELETE", "/v1/role-grants/" + grant, asOther, null).statusCode())
        .isEqualTo(404);
    assertThat(
            json(callWith("POST", "/v1/role-grants", asOther, give(owner, "manager")))
                .path("code")
                .asString())
        .isEqualTo("PERSON_NOT_FOUND");
    for (String role :
        List.of("library.review", "staff.admin", "library_owner", "school_admin", "teacher", "x")) {
      assertThat(callWith("POST", "/v1/role-grants", asOther, give(other, role)).statusCode())
          .as(role)
          .isEqualTo(400);
    }
    assertThat(
            callWith("POST", "/v1/role-grants", token(other), give(other, "manager")).statusCode())
        .isEqualTo(403);
    assertThat(callWith("POST", "/v1/role-grants", asOther, "{}").statusCode()).isEqualTo(400);
    assertThat(call("GET", "/v1/me/role-grants", null, null).statusCode()).isEqualTo(401);

    // The database itself says no too.
    int seen =
        CallerContext.callAs(
            Caller.account(other, theirs),
            () ->
                transactions.execute(s ->
                    jdbc.queryForObject(
                        "select count(*) from role_grants where tenant_id = ?",
                        Integer.class,
                        tenant)));
    assertThat(seen).isZero();
  }

  @Test
  void theLastOwnerStaysEvenWhenTwoLeaveAtOnce() throws Exception {
    UUID owner = Ids.newId();
    UUID tenant = approved(owner);
    String first = grant(owner, tenant, "library_owner");
    HttpResponse<String> alone = call("DELETE", "/v1/role-grants/" + first, owner, null);
    assertThat(alone.statusCode()).isEqualTo(409);
    assertThat(json(alone).path("code").asString()).isEqualTo("LAST_OWNER");

    UUID second = Ids.newId();
    publish(
        "library.application.decided.v1",
        tenant.toString(),
        decided(tenant, "library", second, "approved").toByteArray());
    awaitRole(second, tenant, "library_owner");
    String other = grant(second, tenant, "library_owner");
    try (var pool = Executors.newFixedThreadPool(2)) {
      List<Callable<Integer>> both =
          List.of(
              () -> call("DELETE", "/v1/role-grants/" + first, owner, null).statusCode(),
              () -> call("DELETE", "/v1/role-grants/" + other, second, null).statusCode());
      assertThat(pool.invokeAll(both).stream().map(f -> f.resultNow()).toList())
          .containsExactlyInAnyOrder(204, 409);
    }
  }

  @Test
  void theFirstAdministratorMakesPlatformStaff() throws Exception {
    UUID admin = Ids.newId();
    roles.firstPlatformAdmin(admin);
    roles.firstPlatformAdmin(Ids.newId()); // there is one already
    assertThat(grant(admin, Roles.PLATFORM, "staff.admin")).isNotNull();
    String asAdmin = token(admin, Roles.PLATFORM, "staff.admin");
    assertThat(json(callWith("GET", "/v1/role-grants", asAdmin, null)).path("items")).hasSize(1);

    UUID reviewer = Ids.newId();
    assertThat(
            json(callWith("POST", "/v1/role-grants", asAdmin, give(reviewer, "library.review")))
                .path("code")
                .asString())
        .as("no such account")
        .isEqualTo("PERSON_NOT_FOUND");
    call("GET", "/v1/me", reviewer, null);
    assertThat(
            callWith("POST", "/v1/role-grants", asAdmin, give(reviewer, "library.review"))
                .statusCode())
        .isEqualTo(201);
    assertThat(callWith("POST", "/v1/role-grants", asAdmin, give(reviewer, "manager")).statusCode())
        .isEqualTo(400);
    String asReviewer = token(reviewer, Roles.PLATFORM, "library.review");
    assertThat(
            callWith("POST", "/v1/role-grants", asReviewer, give(reviewer, "staff.admin"))
                .statusCode())
        .isEqualTo(403);
    assertThat(
            call(
                    "DELETE",
                    "/v1/role-grants/" + grant(admin, Roles.PLATFORM, "staff.admin"),
                    admin,
                    null)
                .statusCode())
        .isEqualTo(409);
  }

  @Test
  void anErasedPersonsRolesGoAndNoneComesLater() throws Exception {
    UUID owner = Ids.newId();
    UUID tenant = approved(owner);
    UUID ada = Ids.newId();
    join(tenant, ada, "librarian");
    call("POST", "/v1/me/deletion", ada, null);
    CLOCK.advance(Duration.ofDays(31));
    deletions.sweep();
    String asOwner = token(owner, tenant, "library_owner");
    assertThat(json(callWith("GET", "/v1/role-grants", asOwner, null)).path("items")).hasSize(1);

    publish("library.staff-invitation.accepted.v1", "k", accepted(tenant, ada, "manager"));
    UUID bob = Ids.newId();
    publish("library.staff-invitation.accepted.v1", "k", accepted(tenant, bob, "manager"));
    awaitRole(bob, tenant, "manager");
    assertThat(json(callWith("GET", "/v1/role-grants", asOwner, null)).path("items")).hasSize(2);
  }
}

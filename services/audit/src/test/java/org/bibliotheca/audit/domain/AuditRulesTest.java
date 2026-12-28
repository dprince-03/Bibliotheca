package org.bibliotheca.audit.domain;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class AuditRulesTest {

  private static final UUID ID = UUID.fromString("01941f2a-0000-7000-8000-000000000001");
  private static final UUID ACCOUNT = UUID.fromString("01941f2a-0000-7000-8000-000000000002");

  static AuditRecord valid() {
    return new AuditRecord(
        ID,
        Instant.parse("2026-12-26T09:30:00Z"),
        "library",
        "library.application.rejected",
        ActorType.ACCOUNT,
        ACCOUNT,
        null,
        "library_application",
        "abc",
        "DOCUMENTS_UNREADABLE",
        "4bf92f3577b34da6a3ce929d0e0e4736",
        null);
  }

  @Test
  void acceptsAWholeRecord() {
    assertThatCode(() -> AuditRules.check(valid())).doesNotThrowAnyException();
  }

  @Test
  void acceptsAServiceActingWithNoTargetOrReason() {
    AuditRecord r = valid();
    assertThatCode(() ->
            AuditRules.check(
                new AuditRecord(
                    r.id(),
                    r.occurredAt(),
                    r.producer(),
                    "auth.keys.rotated",
                    ActorType.SERVICE,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null)))
        .doesNotThrowAnyException();
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "",
        "library",
        "library.rejected",
        "Library.application.rejected",
        "library.application.rejected because",
        "library.application.rejected.v1"
      })
  void refusesAnActionThatIsNotACode(String action) {
    AuditRecord r = valid();
    assertThatThrownBy(() ->
            AuditRules.check(
                new AuditRecord(
                    r.id(),
                    r.occurredAt(),
                    r.producer(),
                    action,
                    r.actorType(),
                    r.actorAccountId(),
                    r.tenantId(),
                    r.targetType(),
                    r.targetId(),
                    r.reasonCode(),
                    r.traceId(),
                    null)))
        .isInstanceOf(InvalidAuditRecord.class);
  }

  @Test
  void refusesFreeTextAsAReason() {
    AuditRecord r = valid();
    assertThatThrownBy(() ->
            AuditRules.check(
                new AuditRecord(
                    r.id(),
                    r.occurredAt(),
                    r.producer(),
                    r.action(),
                    r.actorType(),
                    r.actorAccountId(),
                    r.tenantId(),
                    r.targetType(),
                    r.targetId(),
                    "Ann's documents were blurry",
                    r.traceId(),
                    null)))
        .isInstanceOf(InvalidAuditRecord.class)
        .hasMessageNotContaining("Ann"); // the message names the rule, not the value
  }

  @Test
  void refusesAnAccountActorWithNoAccount() {
    AuditRecord r = valid();
    assertThatThrownBy(() ->
            AuditRules.check(
                new AuditRecord(
                    r.id(),
                    r.occurredAt(),
                    r.producer(),
                    r.action(),
                    ActorType.ACCOUNT,
                    null,
                    r.tenantId(),
                    r.targetType(),
                    r.targetId(),
                    r.reasonCode(),
                    r.traceId(),
                    null)))
        .isInstanceOf(InvalidAuditRecord.class);
  }

  @Test
  void refusesHalfATarget() {
    AuditRecord r = valid();
    assertThatThrownBy(() ->
            AuditRules.check(
                new AuditRecord(
                    r.id(),
                    r.occurredAt(),
                    r.producer(),
                    r.action(),
                    r.actorType(),
                    r.actorAccountId(),
                    r.tenantId(),
                    "library_application",
                    null,
                    r.reasonCode(),
                    r.traceId(),
                    null)))
        .isInstanceOf(InvalidAuditRecord.class);
  }
}

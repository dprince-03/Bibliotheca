package org.bibliotheca.audit.domain;

import java.util.regex.Pattern;

/** What a record must look like before it is kept. The database checks the same rules. */
public final class AuditRules {

  /** {@code <service>.<thing>.<what happened>}, such as {@code library.application.rejected}. */
  static final Pattern ACTION = Pattern.compile("[a-z]+(\\.[a-z][a-z-]*){2,}");

  static final Pattern TARGET_TYPE = Pattern.compile("[a-z][a-z_]*");
  static final Pattern REASON_CODE = Pattern.compile("[A-Z][A-Z0-9]*(_[A-Z0-9]+)*");
  static final Pattern TRACE_ID = Pattern.compile("[0-9a-f]{32}");

  private AuditRules() {}

  /**
   * @throws InvalidAuditRecord naming the first rule the record breaks
   */
  public static void check(AuditRecord record) {
    require(record.id() != null, "the event has no ID");
    require(record.occurredAt() != null, "the event has no time");
    require(record.producer() != null && !record.producer().isBlank(), "the event has no producer");
    require(
        record.action() != null && ACTION.matcher(record.action()).matches(),
        "the action code is not valid");
    require(record.actorType() != null, "the actor type is missing");
    require(
        (record.actorType() == ActorType.ACCOUNT) == (record.actorAccountId() != null),
        "an account actor needs an account ID, and only an account actor has one");
    require(
        (record.targetType() == null) == (record.targetId() == null),
        "a target needs both a type and an ID");
    require(
        record.targetType() == null
            || (TARGET_TYPE.matcher(record.targetType()).matches() && !record.targetId().isBlank()),
        "the target is not valid");
    require(
        record.reasonCode() == null || REASON_CODE.matcher(record.reasonCode()).matches(),
        "the reason code is not valid");
    require(
        record.traceId() == null || TRACE_ID.matcher(record.traceId()).matches(),
        "the trace ID is not valid");
  }

  private static void require(boolean rule, String broken) {
    if (!rule) {
      throw new InvalidAuditRecord(broken);
    }
  }
}

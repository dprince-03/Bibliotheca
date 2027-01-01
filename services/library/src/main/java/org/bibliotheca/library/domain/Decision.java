package org.bibliotheca.library.domain;

import java.util.Arrays;

/**
 * What platform staff decided about an application (LIB-02).
 *
 * @param reasonCode a stable code, the only part of the reason that events carry
 * @param reason what the owner is told, in the reviewer's words
 */
public record Decision(Outcome outcome, String reasonCode, String reason) {

  public static final int REASON_MAX = 1000;

  /** Why an application was not approved. */
  public enum ReasonCode {
    DOCUMENTS_MISSING,
    DOCUMENTS_UNREADABLE,
    DETAILS_DO_NOT_MATCH,
    NOT_GENUINE,
    ALREADY_REGISTERED,
    OTHER
  }

  public enum Outcome {
    APPROVED(TenantStatus.APPROVED, "library.application.approved"),
    REJECTED(TenantStatus.REJECTED, "library.application.rejected"),
    NEEDS_INFORMATION(TenantStatus.NEEDS_INFORMATION, "library.application.information-requested");

    private final TenantStatus status;
    private final String auditAction;

    Outcome(TenantStatus status, String auditAction) {
      this.status = status;
      this.auditAction = auditAction;
    }

    public TenantStatus status() {
      return status;
    }

    public String auditAction() {
      return auditAction;
    }

    public String code() {
      return Codes.of(this);
    }

    public static Outcome parse(String code) {
      return Codes.parse(Outcome.class, code, "DECISION_INVALID", "The decision");
    }
  }

  public Decision {
    boolean known =
        reasonCode != null
            && Arrays.stream(ReasonCode.values()).anyMatch(c -> c.name().equals(reasonCode));
    if (reasonCode == null ? outcome != Outcome.APPROVED : !known) {
      throw new InvalidValue(
          "REASON_CODE_REQUIRED", "Give one of the reason codes, so the owner can be told why.");
    }
    if (reason == null || reason.isBlank()) {
      if (outcome != Outcome.APPROVED) {
        throw new InvalidValue("REASON_REQUIRED", "Tell the owner why.");
      }
      reason = null;
    } else {
      reason = Texts.lines(reason, REASON_MAX, "REASON_INVALID", "The reason");
    }
  }
}

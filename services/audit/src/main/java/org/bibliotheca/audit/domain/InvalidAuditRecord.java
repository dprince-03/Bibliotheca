package org.bibliotheca.audit.domain;

/** A record that breaks a rule. The message names the rule and never quotes the record. */
public class InvalidAuditRecord extends RuntimeException {
  public InvalidAuditRecord(String brokenRule) {
    super(brokenRule, null, false, false);
  }
}

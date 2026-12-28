package org.bibliotheca.audit.domain;

/** Who did a recorded action. */
public enum ActorType {
  /** A signed-in person. */
  ACCOUNT,
  /** A service on its own, such as a scheduled job. */
  SERVICE
}

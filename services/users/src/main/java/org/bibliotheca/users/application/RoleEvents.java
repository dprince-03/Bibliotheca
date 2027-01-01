package org.bibliotheca.users.application;

import org.bibliotheca.users.application.RoleGrants.Grant;

/** Through the outbox, in the caller's transaction. */
public interface RoleEvents {

  /** {@code users.role.granted.v1} */
  void granted(Grant grant);

  /** {@code users.role.revoked.v1} */
  void revoked(Grant grant);
}

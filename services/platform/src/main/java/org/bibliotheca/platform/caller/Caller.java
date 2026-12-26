package org.bibliotheca.platform.caller;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Who a piece of work runs for: a signed-in account, or the service itself (an event consumer, a
 * scheduled job). Staff tokens carry a tenant; reader tokens do not (docs/API.md).
 */
public final class Caller {

  private final UUID accountId;
  private final UUID tenantId;

  private Caller(UUID accountId, UUID tenantId) {
    this.accountId = accountId;
    this.tenantId = tenantId;
  }

  /** A signed-in account, with the tenant from its token if it has one. */
  public static Caller account(UUID accountId, UUID tenantIdOrNull) {
    return new Caller(Objects.requireNonNull(accountId, "accountId"), tenantIdOrNull);
  }

  /** The service itself, working for one tenant or for none. */
  public static Caller system(UUID tenantIdOrNull) {
    return new Caller(null, tenantIdOrNull);
  }

  public Optional<UUID> accountId() {
    return Optional.ofNullable(accountId);
  }

  public Optional<UUID> tenantId() {
    return Optional.ofNullable(tenantId);
  }
}

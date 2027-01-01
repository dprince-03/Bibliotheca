package org.bibliotheca.users.application;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.bibliotheca.platform.ids.Ids;
import org.bibliotheca.users.application.RoleGrants.Grant;
import org.bibliotheca.users.application.RoleRefused.Kind;
import org.bibliotheca.users.domain.AccountStatus;
import org.bibliotheca.users.domain.Roles;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/** Who works in an organisation, and as what (LIB-07). */
@Service
public class StaffRoles {

  private static final Logger log = LoggerFactory.getLogger(StaffRoles.class);
  private static final Set<String> MAY_SEE = Set.of("manager");

  /** Who is asking, and for which organisation, as their token says. */
  public record Staff(UUID accountId, UUID tenantIdOrNull, Set<String> roles) {}

  private final RoleGrants grants;
  private final People people;
  private final RoleEvents events;
  private final AuditTrail audit;
  private final TransactionTemplate transactions;
  private final Clock clock;

  public StaffRoles(
      RoleGrants grants,
      People people,
      RoleEvents events,
      AuditTrail audit,
      TransactionTemplate transactions,
      Clock clock) {
    this.grants = grants;
    this.people = people;
    this.events = events;
    this.audit = audit;
    this.transactions = transactions;
    this.clock = clock;
  }

  /** An organisation was approved: whoever registered it owns it. In the event's transaction. */
  public void approved(UUID tenantId, String tenantType, UUID owner) {
    fromEvent(tenantId, owner, Roles.ownerOf(tenantType));
  }

  /** An invitation was accepted. In the event's transaction. */
  public void invitationAccepted(UUID tenantId, UUID accountId, String role) {
    fromEvent(tenantId, accountId, role);
  }

  private void fromEvent(UUID tenantId, UUID accountId, String role) {
    people.create(accountId); // auth's event about them may be slower than this one
    if (people.lock(accountId).orElseThrow().status() == AccountStatus.DELETED) {
      log.warn("A role was not given: the account was deleted meanwhile");
      return;
    }
    give(tenantId, accountId, role, null);
  }

  /**
   * Gives a role to someone who already works there, or makes someone platform staff. Anyone else
   * is invited, so they can say no.
   */
  public Grant give(Staff by, UUID accountId, String role) {
    return transactions.execute(status -> {
      UUID tenant = by.tenantIdOrNull();
      if (tenant == null || by.roles().stream().noneMatch(Roles::owner)) {
        throw forbidden();
      }
      if (!Roles.fits(tenant, role) || !Roles.mayGive(by.roles(), role)) {
        throw new RoleRefused(Kind.INVALID, "ROLE_INVALID", "You cannot give this role here.");
      }
      grants.lockTenant(tenant);
      boolean known =
          tenant.equals(Roles.PLATFORM)
              ? people.lock(accountId).filter(p -> p.status() != AccountStatus.DELETED).isPresent()
              : grants.worksThere(tenant, accountId);
      if (!known) {
        throw new RoleRefused(
            Kind.NOT_FOUND,
            "PERSON_NOT_FOUND",
            tenant.equals(Roles.PLATFORM)
                ? "There is no such account."
                : "This person does not work here. Invite them.");
      }
      Grant made = give(tenant, accountId, role, by.accountId());
      if (made == null) {
        throw new RoleRefused(Kind.CONFLICT, "ROLE_ALREADY_HELD", "They already have this role.");
      }
      return made;
    });
  }

  /** Who works there. */
  public List<Grant> in(Staff by, UUID after, int limit) {
    if (by.tenantIdOrNull() == null
        || by.roles().stream().noneMatch(r -> Roles.owner(r) || MAY_SEE.contains(r))) {
      throw forbidden();
    }
    return transactions.execute(status -> grants.in(by.tenantIdOrNull(), after, limit));
  }

  public List<Grant> mine(UUID accountId) {
    return transactions.execute(status -> grants.of(accountId));
  }

  /** An owner takes a role away, or a person gives their own up. */
  public void revoke(Staff by, UUID id) {
    transactions.executeWithoutResult(status -> {
      Grant found = grants.find(id).orElseThrow(StaffRoles::notFound);
      boolean own = found.accountId().equals(by.accountId());
      boolean here = found.tenantId().equals(by.tenantIdOrNull());
      if (!own && !here) {
        throw notFound();
      }
      if (!own && by.roles().stream().noneMatch(Roles::owner)) {
        throw forbidden();
      }
      grants.actAs(found.tenantId());
      grants.lockTenant(found.tenantId());
      if (grants.find(id).isEmpty()) {
        throw notFound(); // taken away while this waited
      }
      if (Roles.owner(found.role()) && grants.holders(found.tenantId(), found.role()) == 1) {
        throw new RoleRefused(
            Kind.CONFLICT,
            "LAST_OWNER",
            "Someone has to stay in charge. Nobody else has this role.");
      }
      grants.revoke(id, by.accountId(), now());
      events.revoked(found);
      audit.role("users.role.revoked", by.accountId(), found.tenantId(), id);
    });
  }

  /**
   * The first platform staff administrator, named in the service's settings. Does nothing once
   * there is one, so a setting left behind cannot bring anyone back.
   */
  public void firstPlatformAdmin(UUID accountId) {
    transactions.executeWithoutResult(status -> {
      grants.actAs(Roles.PLATFORM);
      grants.lockTenant(Roles.PLATFORM);
      if (grants.holders(Roles.PLATFORM, Roles.STAFF_ADMIN) > 0) {
        return;
      }
      people.create(accountId);
      if (people.lock(accountId).orElseThrow().status() == AccountStatus.DELETED) {
        log.warn("The first platform administrator's account was deleted");
        return;
      }
      give(Roles.PLATFORM, accountId, Roles.STAFF_ADMIN, null);
      log.info("The first platform administrator was set up");
    });
  }

  private Grant give(UUID tenantId, UUID accountId, String role, UUID by) {
    UUID id = Ids.newId();
    Instant now = now();
    if (!grants.grant(id, tenantId, accountId, role, by, now)) {
      return null;
    }
    Grant made = grants.find(id).orElseThrow();
    events.granted(made);
    audit.role("users.role.granted", by, tenantId, id);
    return made;
  }

  private static RoleRefused forbidden() {
    return new RoleRefused(Kind.FORBIDDEN, "FORBIDDEN", "Your role here does not allow this.");
  }

  private static RoleRefused notFound() {
    return new RoleRefused(Kind.NOT_FOUND, "NOT_FOUND", "There is no such role, or not for you.");
  }

  private Instant now() {
    return clock.instant().truncatedTo(ChronoUnit.MICROS);
  }
}

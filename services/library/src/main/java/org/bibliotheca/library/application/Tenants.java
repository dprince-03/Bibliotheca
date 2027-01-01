package org.bibliotheca.library.application;

import java.util.List;
import java.util.UUID;
import org.bibliotheca.library.application.ApplicationStore.SavedBranch;
import org.bibliotheca.library.application.TenantStore.Nearby;
import org.bibliotheca.library.application.TenantStore.Tenant;
import org.bibliotheca.library.domain.GeoPoint;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/** Library pages, which anyone may read. Schools are never public. */
@Service
public class Tenants {

  public record Page(Tenant tenant, List<SavedBranch> branches) {}

  private final TenantStore store;
  private final BranchStore branches;
  private final Scopes scopes;
  private final TransactionTemplate transactions;

  public Tenants(
      TenantStore store, BranchStore branches, Scopes scopes, TransactionTemplate transactions) {
    this.store = store;
    this.branches = branches;
    this.scopes = scopes;
    this.transactions = transactions;
  }

  public List<Nearby> nearby(GeoPoint place, int kilometres, int limit) {
    return transactions.execute(status -> {
      scopes.publicPages();
      return store.nearby(place, kilometres * 1000.0, limit);
    });
  }

  /**
   * @param ownTenant the caller's organisation, which they see even when it is a school; or null
   */
  public Page get(UUID id, UUID ownTenant) {
    return transactions.execute(status -> {
      scopes.publicPages();
      Tenant tenant =
          store
              .find(id)
              .filter(t -> t.type().listed() || t.id().equals(ownTenant))
              .orElseThrow(Refused::notFound);
      return new Page(tenant, branches.list(id, null, Branches.MAX_BRANCHES));
    });
  }
}

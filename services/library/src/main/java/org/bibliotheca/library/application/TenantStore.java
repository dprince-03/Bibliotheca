package org.bibliotheca.library.application;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.bibliotheca.library.application.ApplicationStore.SavedBranch;
import org.bibliotheca.library.domain.GeoPoint;
import org.bibliotheca.library.domain.TenantType;

/** Approved organisations, as other people see them. */
public interface TenantStore {

  record Tenant(UUID id, TenantType type, String name, String country) {}

  /** A library and its branch nearest to the place asked about. */
  record Nearby(Tenant tenant, SavedBranch branch, double metres) {}

  /** Approved libraries with an open branch in the circle, nearest first. */
  List<Nearby> nearby(GeoPoint place, double metres, int limit);

  /** An approved organisation the transaction may see. */
  Optional<Tenant> find(UUID id);
}

package org.bibliotheca.library.api;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bibliotheca.library.application.ApplicationStore.SavedBranch;
import org.bibliotheca.library.domain.BranchDetails;
import org.bibliotheca.library.domain.GeoPoint;
import org.bibliotheca.library.domain.OpeningHours;

/** Branches as JSON. */
final class BranchBodies {

  private BranchBodies() {}

  record LocationBody(Double latitude, Double longitude) {

    static LocationBody of(GeoPoint p) {
      return p == null ? null : new LocationBody(p.latitude(), p.longitude());
    }
  }

  record BranchForm(
      String name,
      String address,
      LocationBody location,
      Map<String, List<OpeningHours.Period>> openingHours) {

    BranchDetails details() {
      return new BranchDetails(
          name,
          address,
          location == null ? null : GeoPoint.of(location.latitude(), location.longitude()),
          new OpeningHours(openingHours));
    }
  }

  record BranchBody(
      UUID id,
      String name,
      String address,
      LocationBody location,
      Map<String, List<OpeningHours.Period>> openingHours) {

    static BranchBody of(SavedBranch b) {
      BranchDetails d = b.details();
      return new BranchBody(
          b.id(), d.name(), d.address(), LocationBody.of(d.location()), d.openingHours().days());
    }
  }
}

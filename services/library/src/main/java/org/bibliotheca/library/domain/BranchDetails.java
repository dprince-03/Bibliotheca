package org.bibliotheca.library.domain;

/**
 * What people know about a branch.
 *
 * @param address null only in an unfinished application
 * @param location null only in an unfinished application
 */
public record BranchDetails(
    String name, String address, GeoPoint location, OpeningHours openingHours) {

  public static final int NAME_MAX = 120;
  public static final int ADDRESS_MAX = 300;

  public BranchDetails {
    name = Texts.line(name, NAME_MAX, "BRANCH_NAME_INVALID", "A branch's name");
    if (address != null) {
      address = Texts.line(address, ADDRESS_MAX, "ADDRESS_INVALID", "An address");
    }
    openingHours = openingHours == null ? OpeningHours.NONE : openingHours;
  }

  public boolean complete() {
    return address != null && location != null;
  }

  /**
   * @throws InvalidValue unless everything is there
   */
  public BranchDetails requireComplete() {
    if (address == null) {
      throw new InvalidValue("ADDRESS_INVALID", "A branch needs an address.");
    }
    if (location == null) {
      throw new InvalidValue("LOCATION_INVALID", "A branch needs a location.");
    }
    return this;
  }
}

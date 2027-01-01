package org.bibliotheca.library.domain;

/** A place on the map, in degrees (WGS 84). */
public record GeoPoint(double latitude, double longitude) {

  public GeoPoint {
    // Written so that NaN fails too.
    if (!(latitude >= -90 && latitude <= 90 && longitude >= -180 && longitude <= 180)) {
      throw new InvalidValue(
          "LOCATION_INVALID", "Latitude is from -90 to 90 and longitude from -180 to 180.");
    }
  }

  /**
   * @throws InvalidValue when either is missing
   */
  public static GeoPoint of(Double latitude, Double longitude) {
    if (latitude == null || longitude == null) {
      throw new InvalidValue("LOCATION_INVALID", "A location needs a latitude and a longitude.");
    }
    return new GeoPoint(latitude, longitude);
  }
}

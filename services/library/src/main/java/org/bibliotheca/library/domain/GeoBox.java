package org.bibliotheca.library.domain;

/**
 * A box of degrees that holds a whole circle on the map, and a little more. West is greater than
 * east when it crosses the date line.
 */
public record GeoBox(double south, double north, double west, double east) {

  /** Less than the shortest degree of latitude, 110,574 m, so the box is never too small. */
  private static final double METRES_PER_DEGREE = 110_000;

  public static GeoBox around(GeoPoint centre, double metres) {
    double high = metres / METRES_PER_DEGREE;
    double south = Math.max(-90, centre.latitude() - high);
    double north = Math.min(90, centre.latitude() + high);
    // Degrees of longitude shrink towards the poles, so the widest part is the edge nearest one.
    double widest = Math.cos(Math.toRadians(Math.max(Math.abs(south), Math.abs(north))));
    double wide = high / Math.max(widest, 1e-9);
    if (wide >= 180) {
      return new GeoBox(south, north, -180, 180);
    }
    return new GeoBox(
        south, north, wrap(centre.longitude() - wide), wrap(centre.longitude() + wide));
  }

  public boolean crossesDateLine() {
    return west > east;
  }

  private static double wrap(double longitude) {
    return longitude < -180 ? longitude + 360 : longitude > 180 ? longitude - 360 : longitude;
  }
}

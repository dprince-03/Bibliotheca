package org.bibliotheca.platform.ids;

import java.security.SecureRandom;
import java.util.UUID;

/** UUIDv7 identifiers (docs/DATA_MODEL.md): time-ordered, so new rows sort last in an index. */
public final class Ids {

  private static final SecureRandom RANDOM = new SecureRandom();

  private Ids() {}

  /** A new UUIDv7 for the current time. */
  public static UUID newId() {
    return newId(System.currentTimeMillis());
  }

  /** A new UUIDv7 for the given time, so an event ID matches its {@code occurred_at}. */
  public static UUID newId(long epochMillis) {
    byte[] bytes = new byte[16];
    RANDOM.nextBytes(bytes);
    for (int i = 0; i < 6; i++) {
      bytes[i] = (byte) (epochMillis >>> (40 - 8 * i));
    }
    bytes[6] = (byte) ((bytes[6] & 0x0f) | 0x70); // version 7
    bytes[8] = (byte) ((bytes[8] & 0x3f) | 0x80); // IETF variant
    long high = 0;
    long low = 0;
    for (int i = 0; i < 8; i++) {
      high = (high << 8) | (bytes[i] & 0xff);
      low = (low << 8) | (bytes[i + 8] & 0xff);
    }
    return new UUID(high, low);
  }
}

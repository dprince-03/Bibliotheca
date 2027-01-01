package org.bibliotheca.notification.domain;

import java.time.Instant;
import java.util.UUID;

/**
 * A phone or tablet that can receive push.
 *
 * @param id made by the app when it is installed
 * @param pushToken from FCM or APNs; whoever holds it can be sent messages, so it is never shown
 * @param seenAt when the app last registered
 */
public record Device(UUID id, UUID accountId, Platform platform, String pushToken, Instant seenAt) {

  /** Which push service the token belongs to. */
  public enum Platform {
    ANDROID,
    IOS
  }

  @Override
  public String toString() {
    return "Device[id=" + id + ", platform=" + platform + "]"; // no token in a log by accident
  }
}

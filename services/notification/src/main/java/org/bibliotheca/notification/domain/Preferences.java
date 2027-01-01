package org.bibliotheca.notification.domain;

/**
 * What a person chose about optional messages (NTF-02).
 *
 * @param quietHours null when they set none
 */
public record Preferences(boolean push, boolean email, QuietHours quietHours) {

  public static final Preferences DEFAULT = new Preferences(true, true, null);

  /**
   * Whether a message may use the channel. A required message always may, whatever the person
   * chose. The in-app list cannot be turned off: it makes no noise and is where a person looks
   * back.
   */
  public boolean allows(Channel channel, boolean required) {
    return required
        || switch (channel) {
          case IN_APP -> true;
          case PUSH -> push;
          case EMAIL -> email;
        };
  }
}

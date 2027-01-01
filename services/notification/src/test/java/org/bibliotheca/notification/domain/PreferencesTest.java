package org.bibliotheca.notification.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class PreferencesTest {

  @Test
  void optionalMessagesFollowThePersonsChoice() {
    Preferences noPush = new Preferences(false, true, null);
    assertThat(noPush.allows(Channel.PUSH, false)).isFalse();
    assertThat(noPush.allows(Channel.EMAIL, false)).isTrue();
  }

  @Test
  void requiredMessagesAndTheInAppListCannotBeTurnedOff() {
    Preferences nothing = new Preferences(false, false, null);
    for (Channel channel : Channel.values()) {
      assertThat(nothing.allows(channel, true)).as(channel.name()).isTrue();
    }
    assertThat(nothing.allows(Channel.IN_APP, false)).isTrue();
  }
}

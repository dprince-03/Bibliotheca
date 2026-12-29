package org.bibliotheca.auth.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class DeviceNameTest {

  @Test
  void cleansWhatTheAppSends() {
    assertThat(DeviceName.clean("  Firefox \t on\nLinux ")).hasValue("Firefox on Linux");
    assertThat(DeviceName.clean("\u0000\u0007")).isEmpty();
    assertThat(DeviceName.clean(null)).isEmpty();
    assertThat(DeviceName.clean("📱".repeat(70)).orElseThrow().codePointCount(0, 120))
        .isEqualTo(60);
  }
}

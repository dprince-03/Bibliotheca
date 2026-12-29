package org.bibliotheca.auth.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.junit.jupiter.api.Test;

class SecretBoxTest {

  static final String KEY = Base64.getEncoder().encodeToString(new byte[32]);
  static final String OTHER_KEY = Base64.getEncoder().encodeToString("x".repeat(32).getBytes());
  static final byte[] SECRET = "a private key".getBytes(StandardCharsets.UTF_8);

  final SecretBox box = SecretBox.fromBase64(KEY);

  @Test
  void opensWhatItSealed() {
    byte[] sealed = box.seal(SECRET, "row-1");

    assertThat(box.open(sealed, "row-1")).isEqualTo(SECRET);
    assertThat(new String(sealed, StandardCharsets.ISO_8859_1)).doesNotContain("a private key");
    assertThat(box.seal(SECRET, "row-1")).as("a new nonce each time").isNotEqualTo(sealed);
  }

  @Test
  void refusesAChangedValueAnotherRowOrAnotherMasterKey() {
    byte[] sealed = box.seal(SECRET, "row-1");
    byte[] changed = sealed.clone();
    changed[changed.length - 1] ^= 1;

    assertThatThrownBy(() -> box.open(changed, "row-1")).isInstanceOf(IllegalStateException.class);
    assertThatThrownBy(() -> box.open(sealed, "row-2")).isInstanceOf(IllegalStateException.class);
    assertThatThrownBy(() -> SecretBox.fromBase64(OTHER_KEY).open(sealed, "row-1"))
        .isInstanceOf(IllegalStateException.class);
  }

  @Test
  void needsA32ByteMasterKey() {
    assertThatThrownBy(() -> SecretBox.fromBase64(null)).isInstanceOf(IllegalStateException.class);
    assertThatThrownBy(() -> SecretBox.fromBase64("not base64!"))
        .isInstanceOf(IllegalStateException.class);
    assertThatThrownBy(() -> SecretBox.fromBase64(Base64.getEncoder().encodeToString(new byte[16])))
        .isInstanceOf(IllegalStateException.class);
  }
}

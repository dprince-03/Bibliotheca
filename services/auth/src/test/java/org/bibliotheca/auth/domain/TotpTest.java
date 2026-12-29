package org.bibliotheca.auth.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class TotpTest {

  /** RFC 6238, appendix B: the SHA-1 secret, and the last 6 of the 8-digit codes. */
  static final byte[] SECRET = "12345678901234567890".getBytes(StandardCharsets.US_ASCII);

  @Test
  void matchesTheRfcTestVectors() {
    assertThat(Totp.code(SECRET, Totp.step(Instant.ofEpochSecond(59)))).isEqualTo("287082");
    assertThat(Totp.code(SECRET, Totp.step(Instant.ofEpochSecond(1111111109)))).isEqualTo("081804");
    assertThat(Totp.code(SECRET, Totp.step(Instant.ofEpochSecond(1234567890)))).isEqualTo("005924");
    assertThat(Totp.code(SECRET, Totp.step(Instant.ofEpochSecond(20000000000L))))
        .isEqualTo("353130");
  }

  @Test
  void acceptsOneStepEitherSideAndNoStepTwice() {
    Instant now = Instant.ofEpochSecond(1111111109);
    long step = Totp.step(now);
    String previous = Totp.code(SECRET, step - 1);

    assertThat(Totp.verify(SECRET, previous, now, -1)).hasValue(step - 1);
    assertThat(Totp.verify(SECRET, previous, now, step - 1)).as("replayed").isEmpty();
    assertThat(Totp.verify(SECRET, Totp.code(SECRET, step - 2), now, -1)).isEmpty();
    assertThat(Totp.verify(SECRET, Totp.code(SECRET, step + 1), now, -1)).hasValue(step + 1);
    assertThat(Totp.verify(SECRET, "12345", now, -1)).isEmpty();
    assertThat(Totp.verify(SECRET, null, now, -1)).isEmpty();
  }

  @Test
  void writesTheSecretInBase32ForApps() {
    assertThat(Totp.base32(SECRET)).isEqualTo("GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ");
    assertThat(Totp.uri(SECRET, "Bibliotheca"))
        .startsWith("otpauth://totp/Bibliotheca?secret=GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ")
        .contains("&digits=6&period=30");
  }
}

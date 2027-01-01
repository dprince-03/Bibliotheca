package org.bibliotheca.auth.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class PasswordPolicyTest {

  @Test
  void tenToOneHundredAndTwentyEightCharacters() {
    assertThat(PasswordPolicy.check("a".repeat(9)))
        .contains(PasswordPolicy.Problem.PASSWORD_TOO_SHORT);
    assertThat(PasswordPolicy.check("a".repeat(10))).isEmpty();
    assertThat(PasswordPolicy.check("a".repeat(128))).isEmpty();
    assertThat(PasswordPolicy.check("a".repeat(129)))
        .contains(PasswordPolicy.Problem.PASSWORD_TOO_LONG);
    assertThat(PasswordPolicy.check(null)).contains(PasswordPolicy.Problem.PASSWORD_TOO_SHORT);
  }

  @Test
  void countsCharactersNotUtf16Units() {
    String tenEmoji = "😀".repeat(10); // 20 UTF-16 units
    assertThat(PasswordPolicy.check(tenEmoji)).isEmpty();
    assertThat(PasswordPolicy.check("😀".repeat(9)))
        .contains(PasswordPolicy.Problem.PASSWORD_TOO_SHORT);
  }

  @Test
  void halfACharacterCanStillBeHashed() {
    assertThat(PasswordPolicy.normalise("ab\ud800cd")).isEqualTo("ab\ufffdcd");
    assertThat(PasswordPolicy.normalise("😀")).isEqualTo("😀");
  }

  @Test
  void theSamePasswordFromAnyKeyboardIsOne() {
    String composed = "caf\u00e9 au lait!";
    String decomposed = "cafe\u0301 au lait!";
    assertThat(composed).isNotEqualTo(decomposed);
    assertThat(PasswordPolicy.normalise(composed)).isEqualTo(PasswordPolicy.normalise(decomposed));
  }
}

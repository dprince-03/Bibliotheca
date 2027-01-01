package org.bibliotheca.auth.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class EmailAddressTest {

  @Test
  void keepsWhatWasTypedTrimmedAndComparesWithoutCase() {
    EmailAddress email = EmailAddress.parse("  Ada.Lovelace@Example.ORG ").orElseThrow();

    assertThat(email.value()).isEqualTo("Ada.Lovelace@Example.ORG");
    assertThat(email.key()).isEqualTo("ada.lovelace@example.org");
    assertThat(email.toString()).doesNotContain("Ada");
  }

  @Test
  void acceptsAddressesInAnyAlphabet() {
    assertThat(EmailAddress.parse("o'brien+books@example.org")).isPresent();
    assertThat(EmailAddress.parse("adébáyọ̀@例え.jp")).isPresent();
    assertThat(EmailAddress.parse("𠮷田@example.org")).as("outside the 16-bit range").isPresent();
  }

  @Test
  void refusesWhatCannotBeAnAddress() {
    assertThat(EmailAddress.parse(null)).isEmpty();
    assertThat(EmailAddress.parse("no-at-sign")).isEmpty();
    for (String c :
        List.of("\0", "\r", "\ud800", "\u202e", "\u200b", "\u2028", ",", ";", "<", "\"")) {
      assertThat(EmailAddress.parse("a" + c + "b@example.org")).isEmpty();
      assertThat(EmailAddress.parse("a@exam" + c + "ple.org")).isEmpty();
    }
    assertThat(EmailAddress.parse("two@@example.org")).isEmpty();
    assertThat(EmailAddress.parse("no-domain-dot@example")).isEmpty();
    assertThat(EmailAddress.parse("spa ce@example.org")).isEmpty();
    assertThat(EmailAddress.parse("x".repeat(65) + "@example.org")).isEmpty();
    assertThat(EmailAddress.parse("a@" + "b".repeat(250) + ".org")).isEmpty();
  }
}

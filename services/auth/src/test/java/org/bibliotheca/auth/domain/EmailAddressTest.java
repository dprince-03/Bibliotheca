package org.bibliotheca.auth.domain;

import static org.assertj.core.api.Assertions.assertThat;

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
  void refusesWhatCannotBeAnAddress() {
    assertThat(EmailAddress.parse(null)).isEmpty();
    assertThat(EmailAddress.parse("no-at-sign")).isEmpty();
    assertThat(EmailAddress.parse("two@@example.org")).isEmpty();
    assertThat(EmailAddress.parse("no-domain-dot@example")).isEmpty();
    assertThat(EmailAddress.parse("spa ce@example.org")).isEmpty();
    assertThat(EmailAddress.parse("x".repeat(65) + "@example.org")).isEmpty();
    assertThat(EmailAddress.parse("a@" + "b".repeat(250) + ".org")).isEmpty();
  }
}

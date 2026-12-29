package org.bibliotheca.auth.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class BackupCodesTest {

  @Test
  void tenReadableCodesWithoutLookAlikes() {
    List<String> codes = BackupCodes.create();

    assertThat(codes).hasSize(10).allMatch(c -> c.matches("[2-9A-HJKMNP-Z]{5}-[2-9A-HJKMNP-Z]{5}"));
    assertThat(new HashSet<>(codes)).hasSize(10);
  }

  @Test
  void aCodeTypedByHandStillMatchesButOnlyForItsAccount() {
    UUID account = UUID.randomUUID();
    String code = BackupCodes.create().getFirst();
    String typed = " " + code.toLowerCase().replace("-", " ") + " ";

    assertThat(BackupCodes.looksLikeOne(typed)).isTrue();
    assertThat(BackupCodes.looksLikeOne("123456")).isFalse();
    assertThat(BackupCodes.hash(account, typed)).isEqualTo(BackupCodes.hash(account, code));
    assertThat(BackupCodes.hash(UUID.randomUUID(), code))
        .isNotEqualTo(BackupCodes.hash(account, code));
  }
}

package org.bibliotheca.platform.ids;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class IdsTest {

  @Test
  void isAVersion7Uuid() {
    UUID id = Ids.newId();
    assertThat(id.version()).isEqualTo(7);
    assertThat(id.variant()).isEqualTo(2);
  }

  @Test
  void startsWithTheTimeInMilliseconds() {
    long millis = 1_798_276_200_123L;
    UUID id = Ids.newId(millis);
    assertThat(id.getMostSignificantBits() >>> 16).isEqualTo(millis);
  }

  @Test
  void laterIdsSortAfterEarlierOnes() {
    UUID earlier = Ids.newId(1_000_000L);
    UUID later = Ids.newId(1_000_001L);
    assertThat(earlier.toString()).isLessThan(later.toString());
  }
}

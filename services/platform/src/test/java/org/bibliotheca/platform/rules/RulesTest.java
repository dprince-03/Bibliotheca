package org.bibliotheca.platform.rules;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.bibliotheca.platform.problem.ProblemException;
import org.bibliotheca.platform.web.Web;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class RulesTest {

  enum Shade {
    DARK_BLUE,
    RED
  }

  @Test
  void trimsAndCountsWhatPeopleSee() {
    assertThat(Texts.line("  Ọjà  ", 3, "X", "It")).isEqualTo("Ọjà".strip());
    assertThat(Texts.lines("a\nb", 3, "X", "It")).isEqualTo("a\nb");
    assertThat(Texts.lineOrNull(null, 3, "X", "It")).isNull();
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "   ", "abcd", "a\nb", "a\u202eb", "\u200b", "a\u0000"})
  void refusesUnsafeText(String text) {
    assertThatThrownBy(() -> Texts.line(text, 3, "X", "It")).isInstanceOf(InvalidValue.class);
  }

  @Test
  void codesAreSnakeCase() {
    assertThat(Codes.of(Shade.DARK_BLUE)).isEqualTo("dark_blue");
    assertThat(Codes.parse(Shade.class, "dark_blue", "X", "shade")).isEqualTo(Shade.DARK_BLUE);
    assertThatThrownBy(() -> Codes.parse(Shade.class, "DARK_BLUE", "X", "shade"))
        .hasMessage("shade must be one of: dark_blue, red.");
    assertThatThrownBy(() -> Codes.parse(Shade.class, null, "X", "shade"))
        .isInstanceOf(InvalidValue.class);
  }

  @Test
  void readsRequestsTheSameWay() {
    assertThat(Web.ifMatch("W/\"12\"")).isEqualTo(12);
    assertThat(Web.ifMatch("12")).isEqualTo(-1);
    assertThatThrownBy(() -> Web.ifMatch(null)).isInstanceOf(ProblemException.class);
    assertThatThrownBy(() -> Web.limit(201)).isInstanceOf(ProblemException.class);
    assertThatThrownBy(() -> Web.idempotencyKey(null)).isInstanceOf(ProblemException.class);
    assertThatThrownBy(() -> Web.idempotencyKey("x")).isInstanceOf(ProblemException.class);
  }
}

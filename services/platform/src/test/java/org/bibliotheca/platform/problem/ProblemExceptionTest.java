package org.bibliotheca.platform.problem;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class ProblemExceptionTest {

  @Test
  void codesAreUpperSnakeCase() {
    assertThatThrownBy(() -> new ProblemException(422, "loanLimit", "Loan limit", "Too many."))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void statusIsAnError() {
    assertThatThrownBy(() -> new ProblemException(200, "OK", "Fine", "Fine."))
        .isInstanceOf(IllegalArgumentException.class);
  }
}

package org.bibliotheca.email.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class TemplatesTest {

  private static final String LINK = "https://app.test/#token=a";

  private final Templates templates = new Templates();

  @Test
  void everyTemplateHasWords() {
    for (String code : Templates.codes()) {
      boolean link = code.equals("verify_email") || code.equals("reset_password");
      Rendered words = templates.render(code, "en", link ? LINK : null);
      assertThat(words.subject()).as(code).isNotBlank().doesNotContain("\n");
      assertThat(words.text()).as(code).hasSizeGreaterThan(80).doesNotContain("[");
      assertThat(words.html()).as(code).contains("<title>" + words.subject() + "</title>");
      assertThat(words.html().contains("<a ")).as(code).isEqualTo(link);
    }
  }

  @Test
  void aLanguageWithoutWordsFallsBackToEnglish() {
    assertThat(templates.render("new_sign_in", "pt-BR", null))
        .isEqualTo(templates.render("new_sign_in", "en", null));
    assertThat(templates.render("new_sign_in", "../../etc", null).subject())
        .isEqualTo("New sign-in to your account");
  }

  @Test
  void refusesAJobThatMakesNoSense() {
    assertThatThrownBy(() -> templates.render("newsletter", "en", null))
        .isInstanceOf(NotSent.class);
    assertThatThrownBy(() -> templates.render("verify_email", "en", null))
        .isInstanceOf(NotSent.class);
    assertThatThrownBy(() -> templates.render("new_sign_in", "en", LINK))
        .isInstanceOf(NotSent.class);
    assertThatThrownBy(() -> templates.render("verify_email", "en", "javascript:alert(1)"))
        .isInstanceOf(NotSent.class);
  }
}

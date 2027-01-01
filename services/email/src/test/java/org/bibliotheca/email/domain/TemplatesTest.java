package org.bibliotheca.email.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class TemplatesTest {

  private static final String LINK = "https://app.test/#token=a";
  private static final Map<String, String> INVITED =
      Map.of("tenant_name", "Ikeja Library", "role", "librarian");

  private final Templates templates = new Templates();

  @Test
  void everyTemplateHasWords() {
    for (String code : Templates.codes()) {
      boolean link = Set.of("verify_email", "reset_password", "staff_invitation").contains(code);
      Map<String, String> values = code.equals("staff_invitation") ? INVITED : Map.of();
      Rendered words = templates.render(code, "en", link ? LINK : null, values);
      assertThat(words.subject()).as(code).isNotBlank().doesNotContain("\n");
      assertThat(words.text()).as(code).hasSizeGreaterThan(80).doesNotContain("[", "{");
      assertThat(words.html()).as(code).contains("<title>" + words.subject() + "</title>");
      assertThat(words.html().contains("<a ")).as(code).isEqualTo(link);
    }
  }

  @Test
  void aLanguageWithoutWordsFallsBackToEnglish() {
    assertThat(templates.render("new_sign_in", "pt-BR", null, Map.of()))
        .isEqualTo(templates.render("new_sign_in", "en", null, Map.of()));
    assertThat(templates.render("new_sign_in", "../../etc", null, Map.of()).subject())
        .isEqualTo("New sign-in to your account");
  }

  @Test
  void refusesAJobThatMakesNoSense() {
    assertThatThrownBy(() -> templates.render("newsletter", "en", null, Map.of()))
        .isInstanceOf(NotSent.class);
    assertThatThrownBy(() -> templates.render("verify_email", "en", null, Map.of()))
        .isInstanceOf(NotSent.class);
    assertThatThrownBy(() -> templates.render("new_sign_in", "en", LINK, Map.of()))
        .isInstanceOf(NotSent.class);
    assertThatThrownBy(
            () -> templates.render("verify_email", "en", "javascript:alert(1)", Map.of()))
        .isInstanceOf(NotSent.class);
  }

  @Test
  void anInvitationNamesTheOrganisationAndTheRole() {
    Rendered words = templates.render("staff_invitation", "en", LINK, INVITED);
    assertThat(words.text()).contains("Ikeja Library would like you to join", "as a librarian.");
    assertThat(words.html()).contains("Ikeja Library would like you to join");
  }

  /** People choose an organisation's name, so it may try to be more than a name. */
  @Test
  void aNameStaysAName() {
    Rendered words =
        templates.render(
            "staff_invitation",
            "en",
            LINK,
            Map.of("tenant_name", "<a href=x>{role}</a> $1 \\", "role", "teacher"));
    assertThat(words.html()).contains("&lt;a href=x&gt;{role}&lt;/a&gt; $1 \\ would like");
    assertThat(words.subject()).doesNotContain("href");
  }

  @Test
  void refusesValuesThatMakeNoSense() {
    for (Map<String, String> values :
        List.of(
            Map.<String, String>of(),
            Map.of("tenant_name", "Ikeja Library"),
            Map.of("tenant_name", "Ikeja Library", "role", "owner"),
            Map.of("tenant_name", "Ikeja Library", "role", "../verify_email"),
            Map.of("tenant_name", "Ikeja Library", "role", "teacher", "more", "x"),
            Map.of("tenant_name", " ", "role", "teacher"),
            Map.of("tenant_name", "x".repeat(201), "role", "teacher"),
            Map.of("tenant_name", "Ikeja\n\nLibrary", "role", "teacher"),
            Map.of("tenant_name", "Ikeja \u202e Library", "role", "teacher"))) {
      assertThatThrownBy(() -> templates.render("staff_invitation", "en", LINK, values))
          .as(values.toString())
          .isInstanceOf(NotSent.class);
    }
    assertThatThrownBy(() -> templates.render("new_sign_in", "en", null, Map.of("role", "teacher")))
        .isInstanceOf(NotSent.class);
  }
}

package org.bibliotheca.users.application;

import java.util.UUID;
import org.bibliotheca.users.domain.AccountStatus;
import org.bibliotheca.users.domain.Preferences;
import org.bibliotheca.users.domain.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/** The signed-in person's own account, profile and preferences ({@code /v1/me}). */
@Service
public class Me {

  public record ProfileChange(
      Change<String> displayName, Change<String> language, Change<String> country) {}

  public record PreferencesChange(
      Change<Boolean> lowDataMode,
      Change<String> theme,
      Change<String> textSize,
      Change<Boolean> dyslexiaFont,
      Change<Boolean> reduceMotion) {}

  private final People people;
  private final TransactionTemplate transactions;

  public Me(People people, TransactionTemplate transactions) {
    this.people = people;
    this.transactions = transactions;
  }

  /**
   * The person. A valid token proves auth has the account, so if auth's event has not arrived yet
   * the account is made now; the event then changes nothing.
   *
   * @throws ProfileRefused {@code ACCOUNT_DELETED} for an account that was deleted
   */
  public People.Person get(UUID accountId) {
    return transactions.execute(status -> current(accountId));
  }

  /**
   * @throws ProfileRefused for an invalid field, or {@code ACCOUNT_DELETED}
   */
  public People.Person changeProfile(UUID accountId, ProfileChange change) {
    return transactions.execute(status -> {
      People.Person person = current(accountId);
      Profile old = person.profile();
      Profile next =
          new Profile(
              change.displayName().given()
                  ? Profile.cleanName(change.displayName().value())
                  : old.displayName(),
              change.language().or(old.language()),
              change.country().or(old.country()));
      next.problem()
          .ifPresent(code -> {
            throw new ProfileRefused(code, message(code));
          });
      people.saveProfile(accountId, next);
      return new People.Person(accountId, person.status(), next, person.preferences());
    });
  }

  /**
   * @throws ProfileRefused for an invalid value, or {@code ACCOUNT_DELETED}
   */
  public People.Person changePreferences(UUID accountId, PreferencesChange change) {
    return transactions.execute(status -> {
      People.Person person = current(accountId);
      Preferences old = person.preferences();
      if (anyCleared(change)) {
        throw new ProfileRefused("PREFERENCE_REQUIRED", "Preferences cannot be cleared.");
      }
      Preferences next;
      try {
        next =
            new Preferences(
                change.lowDataMode().or(old.lowDataMode()),
                change.theme().or(old.theme()),
                change.textSize().or(old.textSize()),
                change.dyslexiaFont().or(old.dyslexiaFont()),
                change.reduceMotion().or(old.reduceMotion()));
      } catch (IllegalArgumentException e) {
        throw new ProfileRefused(e.getMessage(), message(e.getMessage()));
      }
      people.savePreferences(accountId, next);
      return new People.Person(accountId, person.status(), person.profile(), next);
    });
  }

  /**
   * The person, made if missing, inside the caller's transaction.
   *
   * @throws ProfileRefused {@code ACCOUNT_DELETED}
   */
  People.Person current(UUID accountId) {
    people.create(accountId);
    People.Person person = people.lock(accountId).orElseThrow();
    if (person.status() == AccountStatus.DELETED) {
      throw new ProfileRefused("ACCOUNT_DELETED", "This account has been deleted.");
    }
    return person;
  }

  private static boolean anyCleared(PreferencesChange c) {
    return cleared(c.lowDataMode())
        || cleared(c.theme())
        || cleared(c.textSize())
        || cleared(c.dyslexiaFont())
        || cleared(c.reduceMotion());
  }

  private static boolean cleared(Change<?> change) {
    return change.given() && change.value() == null;
  }

  private static String message(String code) {
    return switch (code) {
      case "DISPLAY_NAME_INVALID" ->
          "Use 1 to " + Profile.DISPLAY_NAME_MAX + " characters, with no control characters.";
      case "LANGUAGE_INVALID" -> "Use a language tag such as en or pt-BR.";
      case "COUNTRY_INVALID" -> "Use a two-letter country code such as NG.";
      case "THEME_INVALID" -> "Use one of: " + String.join(", ", Preferences.THEMES) + ".";
      case "TEXT_SIZE_INVALID" -> "Use one of: " + String.join(", ", Preferences.TEXT_SIZES) + ".";
      default -> "This value is not valid.";
    };
  }
}

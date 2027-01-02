package org.bibliotheca.books;

import static org.assertj.core.api.Assertions.assertThat;

import org.bibliotheca.platform.ids.Ids;
import org.bibliotheca.platform.testing.Answer;
import org.bibliotheca.platform.testing.OtherServices;
import org.bibliotheca.platform.testing.Person;
import org.junit.jupiter.api.Test;

/** Filling in a book from its ISBN. Open Library's answers are copied from the real one. */
class IsbnSuggestionTest extends IntegrationTest {

  private final Person librarian = Person.staff(Ids.newId(), "librarian");

  private static void known(String isbn, int status, String details) {
    String key = "ISBN:" + isbn;
    OtherServices.answer(
        "GET /api/books?bibkeys=" + key + "&format=json&jscmd=details",
        status,
        details == null ? "{}" : "{\"" + key + "\": {\"details\": " + details + "}}");
  }

  private Answer suggestion(String isbn) {
    return call("GET", "/v1/formats/" + isbn + "/suggestion", librarian, null);
  }

  @Test
  void fillsInWhatIsKnown() {
    known(
        "9782070612758",
        200,
        """
        {"title": "Le Petit Prince", "publishers": ["Editions Gallimard"],
         "authors": [{"key": "/authors/OL31901A", "name": "Antoine de Saint-Exupéry"}],
         "languages": [{"key": "/languages/fre"}]}\
        """);
    Answer found = suggestion("2070612759");
    assertThat(found.status()).isEqualTo(200);
    assertThat(found.text("title")).isEqualTo("Le Petit Prince");
    assertThat(found.text("language")).isEqualTo("fr");
    assertThat(found.body().path("contributors").path(0).path("name").asString())
        .isEqualTo("Antoine de Saint-Exupéry");
    assertThat(found.body().path("formats").path(0).path("isbn").asString())
        .isEqualTo("9782070612758");
    // It can be sent on as it is.
    created(librarian, found.raw().body());
  }

  @Test
  void leavesOutWhatIsUnfit() {
    String isbn = isbn();
    known(
        isbn,
        200,
        """
        {"title": "Fine", "subtitle": "turned \\u202e around", "languages": [{"key": "/languages/eng"}],
         "authors": [{"name": "Good"}, {"name": "two\\nlines"}, {"name": 5}, {}]}\
        """);
    Answer found = suggestion(isbn);
    assertThat(found.status()).isEqualTo(200);
    assertThat(found.text("title")).isEqualTo("Fine");
    assertThat(found.text("subtitle")).isNull();
    assertThat(found.body().path("contributors")).hasSize(1);
  }

  @Test
  void saysWhenNothingIsKnownOrNobodyAnswers() {
    String unknown = isbn();
    known(unknown, 200, null);
    assertThat(suggestion(unknown).code()).isEqualTo("ISBN_NOT_FOUND");
    assertThat(suggestion("123").text("code")).isEqualTo("ISBN_INVALID");
    String broken = isbn();
    known(broken, 500, null);
    Answer down = suggestion(broken);
    assertThat(down.status()).isEqualTo(503);
    assertThat(down.text("code")).isEqualTo("LOOKUP_UNAVAILABLE");
  }

  @Test
  void isForCataloguersOnly() {
    String path = "/v1/formats/9782070612758/suggestion";
    assertThat(call("GET", path, null, null).status()).isEqualTo(401);
    assertThat(call("GET", path, Person.reader(), null).status()).isEqualTo(403);
  }
}

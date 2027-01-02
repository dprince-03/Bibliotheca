package org.bibliotheca.books;

import static org.assertj.core.api.Assertions.assertThat;

import org.bibliotheca.platform.ids.Ids;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** Filling in a book from its ISBN. Open Library's answers are copied from the real one. */
class IsbnSuggestionTest extends IntegrationTest {

  private final Person librarian = Person.staff(Ids.newId(), "librarian");

  @AfterEach
  void answering() {
    openLibraryStatus = 200;
  }

  private Answer suggestion(String isbn) {
    return call("GET", "/v1/formats/" + isbn + "/suggestion", librarian, null);
  }

  @Test
  void fillsInWhatIsKnown() {
    OPEN_LIBRARY.put(
        "9782070612758",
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
    OPEN_LIBRARY.put(
        isbn,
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
    assertThat(suggestion(isbn()).text("code")).isEqualTo("ISBN_NOT_FOUND");
    assertThat(suggestion("123").text("code")).isEqualTo("ISBN_INVALID");
    openLibraryStatus = 500;
    Answer down = suggestion(isbn());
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

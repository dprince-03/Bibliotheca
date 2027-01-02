package org.bibliotheca.books;

import static org.assertj.core.api.Assertions.assertThat;

import bibliotheca.books.v1.Events.BookPublished;
import bibliotheca.books.v1.Events.BookWithdrawn;
import com.google.protobuf.InvalidProtocolBufferException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;
import org.bibliotheca.platform.ids.Ids;
import org.junit.jupiter.api.Test;

/** A catalogue from first draft to withdrawal, and who may do what. */
class BooksTest extends IntegrationTest {

  private final UUID library = Ids.newId();
  private final Person librarian = Person.staff(library, "librarian");

  @Test
  void keepsEverythingABookSays() {
    String form =
        """
        {"title": "  Things Fall Apart ", "subtitle": "A novel", "language": "en",
         "description": "First line\\nSecond line", "age_rating": 12,
         "subjects": ["Fiction", "Nigeria"],
         "contributors": [{"name": "Chinua Achebe", "role": "author"},
                          {"name": "Pat Reader", "role": "narrator"}],
         "formats": [{"format": "print", "isbn": "0-14-032872-6"}, {"format": "audiobook"}],
         "rights": {"public_domain": false, "territories": ["NG", "GH", "NG"]},
         "accessibility": {"features": ["large_print"], "hazards": [], "summary": "Clear type"}}\
        """;
    Answer made = created(librarian, form);
    assertThat(made.raw().headers().firstValue("Location"))
        .hasValue("/v1/books/" + made.text("id"));

    Answer read = call("GET", "/v1/books/" + made.text("id"), librarian, null);

    assertThat(read.body()).isEqualTo(made.body());
    assertThat(read.text("status")).isEqualTo("draft");
    assertThat(read.text("title")).isEqualTo("Things Fall Apart");
    assertThat(read.text("description")).isEqualTo("First line\nSecond line");
    assertThat(read.body().path("contributors").path(1).path("role").asString())
        .isEqualTo("narrator");
    assertThat(read.body().path("formats").path(0).path("isbn").asString())
        .isEqualTo("9780140328721");
    assertThat(read.body().path("formats").path(1).path("isbn").isNull()).isTrue();
    assertThat(read.body().path("rights").path("territories")).hasSize(2);
    assertThat(read.body().path("accessibility").path("summary").asString())
        .isEqualTo("Clear type");
  }

  @Test
  void readersSeeABookOnlyWhilePublished() {
    String id = created(librarian, form("Hidden at first", isbn())).text("id");
    Person reader = Person.reader();
    assertThat(call("GET", "/v1/books/" + id, null, null).status()).isEqualTo(404);
    assertThat(call("GET", "/v1/books/" + id, reader, null).status()).isEqualTo(404);
    assertThat(
            call("GET", "/v1/books/" + id, Person.staff(Ids.newId(), "librarian"), null).status())
        .isEqualTo(404);

    Answer shown = call("POST", "/v1/books/" + id + "/publication", librarian, null);
    assertThat(shown.text("status")).isEqualTo("published");
    Answer page = call("GET", "/v1/books/" + id, null, null);
    assertThat(page.status()).isEqualTo(200);
    assertThat(page.body().path("formats")).hasSize(1);
    assertThat(page.body().path("contributors")).hasSize(1);
    assertThat(call("GET", "/v1/books?tenant_id=" + library, null, null).body().path("items"))
        .hasSize(1);

    assertThat(call("POST", "/v1/books/" + id + "/withdrawal", librarian, null).text("status"))
        .isEqualTo("withdrawn");
    assertThat(call("GET", "/v1/books/" + id, null, null).status()).isEqualTo(404);
    assertThat(call("GET", "/v1/books?tenant_id=" + library, reader, null).body().path("items"))
        .isEmpty();
    assertThat(call("GET", "/v1/books/" + id, librarian, null).status()).isEqualTo(200);

    // And back again.
    assertThat(call("POST", "/v1/books/" + id + "/publication", librarian, null).status())
        .isEqualTo(200);
    assertThat(call("GET", "/v1/books/" + id, null, null).status()).isEqualTo(200);
  }

  @Test
  void otherServicesReadAnyBook() {
    String id = created(librarian, form("Not public", isbn())).text("id");
    String path = "/v1/internal/books/" + id;
    assertThat(callAs("borrow", "GET", path, null).text("tenant_id")).isEqualTo(library.toString());
    assertThat(callAs("email", "GET", path, null).status()).isEqualTo(401);
    assertThat(call("GET", path, librarian, null).status()).isEqualTo(401);
    assertThat(call("GET", path, null, null).status()).isEqualTo(401);
  }

  @Test
  void tellsOthersWithARisingVersion() {
    String id = published(librarian, form("Told", isbn()));
    Answer read = call("GET", "/v1/books/" + id, librarian, null);
    String format = read.body().path("formats").path(0).path("id").asString();
    String changed =
        form("Told again", null).replace("{\"format\"", "{\"id\": \"" + format + "\", \"format\"");
    assertThat(call("PUT", "/v1/books/" + id, librarian, changed, "If-Match", read.etag()).status())
        .isEqualTo(200);
    call("POST", "/v1/books/" + id + "/withdrawal", librarian, null);
    // A repeat changes nothing and tells nobody.
    Answer again = call("POST", "/v1/books/" + id + "/withdrawal", librarian, null);

    assertThat(again.etag()).isEqualTo("\"4\"");
    for (int version : new int[] {2, 3}) {
      assertThat(
              seen(
                  "books.book.published.v1",
                  bytes -> {
                    BookPublished e = published(bytes);
                    return e.getBookId().equals(id)
                        && e.getVersion() == version
                        && e.getTenantId().equals(library.toString())
                        && e.getEnvelope().getTenantId().equals(library.toString());
                  }))
          .isTrue();
    }
    assertThat(
            seen(
                "books.book.withdrawn.v1",
                bytes -> {
                  BookWithdrawn e = withdrawn(bytes);
                  return e.getBookId().equals(id) && e.getVersion() == 4;
                }))
        .isTrue();
  }

  private static BookPublished published(byte[] bytes) {
    try {
      return BookPublished.parseFrom(bytes);
    } catch (InvalidProtocolBufferException e) {
      throw new IllegalStateException(e);
    }
  }

  private static BookWithdrawn withdrawn(byte[] bytes) {
    try {
      return BookWithdrawn.parseFrom(bytes);
    } catch (InvalidProtocolBufferException e) {
      throw new IllegalStateException(e);
    }
  }

  @Test
  void publishingNeedsWhatReadersNeed() {
    String id = created(librarian, "{\"title\": \"Only a title\"}").text("id");
    Answer refused = call("POST", "/v1/books/" + id + "/publication", librarian, null);
    assertThat(refused.status()).isEqualTo(422);
    assertThat(refused.text("code")).isEqualTo("BOOK_INCOMPLETE");
    assertThat(refused.text("detail")).contains("language", "age_rating", "formats");
  }

  @Test
  void aPublishedBookStaysCompleteAndKeepsItsFormats() {
    String id = published(librarian, form("Kept", isbn()));
    Answer read = call("GET", "/v1/books/" + id, librarian, null);

    Answer incomplete =
        call("PUT", "/v1/books/" + id, librarian, "{\"title\": \"x\"}", "If-Match", read.etag());
    assertThat(incomplete.text("code")).isEqualTo("BOOK_INCOMPLETE");
    // The form has a new format in place of the one readers saw.
    Answer swapped =
        call("PUT", "/v1/books/" + id, librarian, form("Kept", isbn()), "If-Match", read.etag());
    assertThat(swapped.status()).isEqualTo(422);
    assertThat(swapped.text("code")).isEqualTo("FORMAT_IN_USE");
    assertThat(call("DELETE", "/v1/books/" + id, librarian, null).text("code"))
        .isEqualTo("BOOK_NOT_DRAFT");
  }

  @Test
  void aDraftMayChangeFreelyAndGo() {
    Answer made = created(librarian, form("Draft", isbn()));
    String path = "/v1/books/" + made.text("id");
    assertThat(call("PUT", path, librarian, "{\"title\": \"Less\"}").status()).isEqualTo(428);
    Answer changed = call("PUT", path, librarian, "{\"title\": \"Less\"}", "If-Match", made.etag());
    assertThat(changed.status()).isEqualTo(200);
    assertThat(changed.body().path("formats")).isEmpty();
    assertThat(
            call("PUT", path, librarian, "{\"title\": \"Late\"}", "If-Match", made.etag()).status())
        .isEqualTo(412);
    assertThat(call("POST", path + "/withdrawal", librarian, null).text("code"))
        .isEqualTo("BOOK_NOT_PUBLISHED");
    assertThat(call("DELETE", path, librarian, null).status()).isEqualTo(204);
    assertThat(call("GET", path, librarian, null).status()).isEqualTo(404);
  }

  @Test
  void anIsbnIsOnceInACatalogue() {
    String isbn = isbn();
    created(librarian, form("First", isbn));
    Answer second = call("POST", "/v1/books", librarian, form("Second", isbn));
    assertThat(second.status()).isEqualTo(409);
    assertThat(second.text("code")).isEqualTo("ISBN_IN_CATALOGUE");
    // Another library has its own catalogue.
    created(Person.staff(Ids.newId(), "manager"), form("Theirs", isbn));
  }

  @Test
  void twoFormatsMaySwapIsbns() {
    String a = isbn();
    String b = isbn();
    Answer made =
        created(
            librarian,
            "{\"title\": \"Swap\", \"formats\": [{\"format\": \"print\", \"isbn\": \"%s\"},"
                    .formatted(a)
                + " {\"format\": \"ebook\", \"isbn\": \"%s\"}]}".formatted(b));
    String body =
        "{\"title\": \"Swap\", \"formats\": "
            + made.body().path("formats").toString().replace(a, "x").replace(b, a).replace("x", b)
            + "}";
    Answer swapped =
        call("PUT", "/v1/books/" + made.text("id"), librarian, body, "If-Match", made.etag());
    assertThat(swapped.status()).as(swapped.raw().body()).isEqualTo(200);
    assertThat(swapped.body().path("formats").path(0).path("isbn").asString()).isEqualTo(b);
  }

  @Test
  void twoEditsAtOnceKeepOnlyOne() {
    Answer made = created(librarian, form("Busy", isbn()));
    List<Integer> statuses =
        IntStream.range(0, 8)
            .mapToObj(i ->
                CompletableFuture.supplyAsync(() ->
                    call(
                            "PUT",
                            "/v1/books/" + made.text("id"),
                            librarian,
                            "{\"title\": \"Edit " + i + "\"}",
                            "If-Match",
                            made.etag())
                        .status()))
            .toList()
            .stream()
            .map(CompletableFuture::join)
            .toList();
    assertThat(statuses).containsOnlyOnce(200).filteredOn(s -> s == 412).hasSize(7);
  }

  @Test
  void onlyCataloguersChangeTheCatalogue() {
    String id = published(librarian, form("Theirs", isbn()));
    String path = "/v1/books/" + id;
    Person teacher = Person.staff(library, "teacher");
    Person other = Person.staff(Ids.newId(), "library_owner");
    for (String[] c :
        new String[][] {
          {"POST", "/v1/books"},
          {"PUT", path},
          {"DELETE", path},
          {"POST", path + "/publication"},
          {"POST", path + "/withdrawal"}
        }) {
      String body = c[0].equals("PUT") || c[1].equals("/v1/books") ? form("x", null) : null;
      assertThat(call(c[0], c[1], null, body, "If-Match", "\"2\"").status())
          .as(c[1])
          .isEqualTo(401);
      for (Person p : List.of(teacher, Person.reader())) {
        assertThat(call(c[0], c[1], p, body, "If-Match", "\"2\"").status()).as(c[1]).isEqualTo(403);
      }
      if (!c[1].equals("/v1/books")) {
        assertThat(call(c[0], c[1], other, body, "If-Match", "\"2\"").status())
            .as(c[1])
            .isEqualTo(404);
      }
    }
    assertThat(call("GET", "/v1/books", null, null).status()).isEqualTo(401);
    assertThat(call("GET", "/v1/books", Person.reader(), null).status()).isEqualTo(403);
    assertThat(call("GET", "/v1/books", teacher, null).body().path("items")).hasSize(1);
  }

  @Test
  void listsInPagesAndByFilter() {
    String isbn = isbn();
    List<String> ids = new ArrayList<>();
    for (String title : List.of("100% Wool", "100 Wolves", "Under_score", "Underwater", "Last")) {
      ids.add(created(librarian, form(title, title.equals("Last") ? isbn : isbn())).text("id"));
    }
    call("POST", "/v1/books/" + ids.get(1) + "/publication", librarian, null);

    List<String> read = new ArrayList<>();
    String cursor = "";
    do {
      Answer page = call("GET", "/v1/books?limit=2" + cursor, librarian, null);
      page.body().path("items").forEach(b -> read.add(b.path("id").asString()));
      String next = page.text("next_cursor");
      cursor = next == null ? null : "&cursor=" + next;
    } while (cursor != null);
    assertThat(read).containsExactlyElementsOf(ids.reversed());

    assertThat(titles("isbn=" + isbn)).containsExactly("Last");
    assertThat(titles("status=published")).containsExactly("100 Wolves");
    assertThat(titles("title=100%25")).containsExactly("100% Wool");
    assertThat(titles("title=under_")).containsExactly("Under_score");
    for (String bad :
        List.of(
            "limit=0",
            "limit=201",
            "cursor=x",
            "status=x",
            "isbn=1",
            "title=",
            "tenant_id=x",
            "status=draft&tenant_id=" + library)) {
      assertThat(call("GET", "/v1/books?" + bad, librarian, null).status()).as(bad).isEqualTo(400);
    }
  }

  private List<String> titles(String query) {
    List<String> titles = new ArrayList<>();
    call("GET", "/v1/books?" + query, librarian, null)
        .body()
        .path("items")
        .forEach(b -> titles.add(b.path("title").asString()));
    return titles;
  }

  @Test
  void refusesWhatIsNotABook() {
    for (String bad :
        List.of(
            "{}",
            "{\"title\": \"\"}",
            "{\"title\": \"a\\nb\"}",
            "{\"title\": \"a\", \"language\": \"english\"}",
            "{\"title\": \"a\", \"age_rating\": 13}",
            "{\"title\": \"a\", \"formats\": [null]}",
            "{\"title\": \"a\", \"formats\": [{}]}",
            "{\"title\": \"a\", \"formats\": [{\"format\": \"print\", \"isbn\": \"123\"}]}",
            "{\"title\": \"a\", \"formats\": [{\"format\": \"print\", \"id\": \""
                + Ids.newId()
                + "\"}]}",
            "{\"title\": \"a\", \"contributors\": [{\"name\": \"x\"}]}",
            "{\"title\": \"a\", \"rights\": {\"territories\": [\"XX\"]}}",
            "{\"title\": \"a\", \"accessibility\": {\"features\": [\"magic\"]}}",
            "{\"title\": \"a\", \"subjects\": [null]}",
            "{\"title\": \"a\", \"status\": \"published\"}",
            "[]")) {
      assertThat(call("POST", "/v1/books", librarian, bad).status()).as(bad).isEqualTo(400);
    }
  }
}

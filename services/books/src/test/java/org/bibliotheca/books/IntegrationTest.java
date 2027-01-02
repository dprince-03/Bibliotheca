package org.bibliotheca.books;

import java.util.concurrent.atomic.AtomicInteger;
import org.bibliotheca.platform.testing.Answer;
import org.bibliotheca.platform.testing.OtherServices;
import org.bibliotheca.platform.testing.Person;
import org.bibliotheca.platform.testing.ServiceTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** The running service, with what its tests share. */
abstract class IntegrationTest extends ServiceTest {

  @DynamicPropertySource
  static void openLibrary(DynamicPropertyRegistry registry) {
    registry.add("bibliotheca.books.open-library-url", OtherServices::url);
  }

  /** A form with everything readers need. */
  static String form(String title, String isbn) {
    return """
    {"title": "%s", "language": "en", "age_rating": 12, "subjects": ["Fiction"],
     "contributors": [{"name": "Ada Writer", "role": "author"}],
     "formats": [{"format": "print", "isbn": %s}]}\
    """
        .formatted(title, isbn == null ? "null" : "\"" + isbn + "\"");
  }

  /** An ISBN nobody used yet. */
  static String isbn() {
    String twelve = "978%09d".formatted(NEXT_ISBN.incrementAndGet());
    int sum = 0;
    for (int i = 0; i < 12; i++) {
      sum += (twelve.charAt(i) - '0') * (i % 2 == 0 ? 1 : 3);
    }
    return twelve + (10 - sum % 10) % 10;
  }

  private static final AtomicInteger NEXT_ISBN = new AtomicInteger(1000);

  Answer created(Person staff, String form) {
    Answer made = call("POST", "/v1/books", staff, form);
    if (made.status() != 201) {
      throw new IllegalStateException(made.raw().body());
    }
    return made;
  }

  String published(Person staff, String form) {
    String id = created(staff, form).text("id");
    Answer shown = call("POST", "/v1/books/" + id + "/publication", staff, null);
    if (shown.status() != 200) {
      throw new IllegalStateException(shown.raw().body());
    }
    return id;
  }
}

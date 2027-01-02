package org.bibliotheca.books.infrastructure;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import org.bibliotheca.books.application.IsbnLookup;
import org.bibliotheca.books.domain.BookDetails;
import org.bibliotheca.books.domain.BookFormat;
import org.bibliotheca.books.domain.Contributor;
import org.bibliotheca.books.domain.FormatType;
import org.bibliotheca.books.domain.Isbn;
import org.bibliotheca.books.domain.Languages;
import org.bibliotheca.platform.rules.InvalidValue;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Open Library (openlibrary.org). It learns the ISBN and nothing about who asks. Anyone can edit
 * it, so what it says passes the same checks as what people type, and a part that fails them is
 * left out.
 */
@Component
class OpenLibrary implements IsbnLookup {

  private static final Logger log = LoggerFactory.getLogger(OpenLibrary.class);

  /** The gateway gives a look-up 5 seconds. */
  private static final Duration TIMEOUT = Duration.ofSeconds(4);

  private static final int MAX_BYTES = 512 * 1024;
  private static final ObjectMapper JSON = new ObjectMapper();

  private final HttpClient http =
      HttpClient.newBuilder()
          .connectTimeout(Duration.ofSeconds(2))
          .followRedirects(HttpClient.Redirect.NEVER)
          .build();
  private final String url;

  OpenLibrary(@Value("${bibliotheca.books.open-library-url}") String url) {
    this.url = url;
  }

  @Override
  public Optional<BookDetails> find(Isbn isbn) throws Unavailable {
    String key = "ISBN:" + isbn.digits();
    HttpRequest request =
        HttpRequest.newBuilder(
                URI.create(url + "/api/books?bibkeys=" + key + "&format=json&jscmd=details"))
            .timeout(TIMEOUT)
            .header("Accept", "application/json")
            .header("User-Agent", "library-catalogue")
            .build();
    try {
      HttpResponse<InputStream> answer =
          http.send(request, HttpResponse.BodyHandlers.ofInputStream());
      try (InputStream body = answer.body()) {
        if (answer.statusCode() != 200) {
          log.warn("open library answered {}", answer.statusCode());
          throw new Unavailable();
        }
        byte[] bytes = body.readNBytes(MAX_BYTES + 1);
        if (bytes.length > MAX_BYTES) {
          log.warn("open library's answer is too long");
          throw new Unavailable();
        }
        return read(JSON.readTree(bytes).path(key).path("details"), isbn);
      }
    } catch (IOException | JacksonException e) {
      log.warn("open library did not answer: {}", e.getClass().getSimpleName());
      throw new Unavailable();
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new Unavailable();
    }
  }

  static Optional<BookDetails> read(JsonNode details, Isbn isbn) {
    String title = text(details.path("title"), BookDetails.MAX_TITLE);
    if (title == null) {
      return Optional.empty();
    }
    List<Contributor> authors = new ArrayList<>();
    for (JsonNode author : details.path("authors")) {
      String name = text(author.path("name"), Contributor.MAX_NAME);
      if (name != null && authors.size() < BookDetails.MAX_CONTRIBUTORS) {
        attempt(() -> new Contributor(name, Contributor.Role.AUTHOR)).ifPresent(authors::add);
      }
    }
    String language = details.path("languages").path(0).path("key").asString("");
    BookDetails least = attempt(() -> details(title, null, null, authors, isbn)).orElse(null);
    if (least == null) {
      return Optional.empty();
    }
    String subtitle = text(details.path("subtitle"), BookDetails.MAX_TITLE);
    String code = Languages.fromRecord(language.replace("/languages/", "")).orElse(null);
    return Optional.of(attempt(() -> details(title, subtitle, code, authors, isbn)).orElse(least));
  }

  /** In print unless a person says otherwise: its format field is free text. */
  private static BookDetails details(
      String title, String subtitle, String language, List<Contributor> authors, Isbn isbn) {
    return new BookDetails(
        title,
        subtitle,
        language,
        null,
        null,
        List.of(),
        authors,
        List.of(new BookFormat(null, FormatType.PRINT, isbn)),
        null,
        null);
  }

  private static String text(JsonNode node, int max) {
    String value = node.isString() ? node.asString().strip() : "";
    return value.isEmpty() || value.codePointCount(0, value.length()) > max ? null : value;
  }

  private static <T> Optional<T> attempt(Supplier<T> part) {
    try {
      return Optional.of(part.get());
    } catch (InvalidValue e) {
      return Optional.empty();
    }
  }
}

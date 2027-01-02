package org.bibliotheca.borrow.infrastructure;

import java.net.URI;
import java.util.UUID;
import java.util.function.Function;
import org.bibliotheca.borrow.application.Neighbours;
import org.bibliotheca.platform.calls.ServiceCalls;
import org.bibliotheca.platform.calls.ServiceCalls.NoAnswer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

@Component
class HttpNeighbours implements Neighbours {

  private static final Logger log = LoggerFactory.getLogger(HttpNeighbours.class);

  private final ServiceCalls calls;
  private final URI books;
  private final URI library;

  HttpNeighbours(
      ServiceCalls calls,
      @Value("${bibliotheca.borrow.books-url}") URI books,
      @Value("${bibliotheca.borrow.library-url}") URI library) {
    this.calls = calls;
    this.books = books;
    this.library = library;
  }

  @Override
  public Found printedBook(UUID tenantId, UUID bookId) {
    return ask(
        "books",
        books.resolve("/v1/internal/books/" + bookId),
        book -> {
          if (!tenantId.toString().equals(book.path("tenant_id").asString(""))) {
            return Found.NO;
          }
          for (JsonNode format : book.path("formats")) {
            if ("print".equals(format.path("format").asString(""))) {
              return Found.YES;
            }
          }
          return Found.NOT_PRINTED;
        });
  }

  @Override
  public Found branch(UUID tenantId, UUID branchId) {
    return ask(
        "library",
        library.resolve("/v1/internal/tenants/" + tenantId + "/branches/" + branchId),
        branch -> Found.YES);
  }

  private Found ask(String service, URI what, Function<JsonNode, Found> read) {
    try {
      ServiceCalls.Reply reply = calls.call(service, "GET", what, null);
      return switch (reply.status()) {
        case 200 -> read.apply(reply.json());
        case 404 -> Found.NO;
        default -> throw new NoAnswer("status was " + reply.status());
      };
    } catch (NoAnswer e) {
      log.warn("{} did not answer: {}", service, e.getMessage());
      return Found.NO_ANSWER;
    }
  }
}

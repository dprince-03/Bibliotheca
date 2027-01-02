package org.bibliotheca.borrow;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.bibliotheca.platform.ids.Ids;
import org.bibliotheca.platform.testing.Answer;
import org.bibliotheca.platform.testing.OtherServices;
import org.bibliotheca.platform.testing.Person;
import org.bibliotheca.platform.testing.ServiceTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** The running service, with what its tests share. */
abstract class IntegrationTest extends ServiceTest {

  private static final AtomicInteger NEXT_BARCODE = new AtomicInteger();

  @DynamicPropertySource
  static void neighbours(DynamicPropertyRegistry registry) {
    registry.add("bibliotheca.borrow.books-url", OtherServices::url);
    registry.add("bibliotheca.borrow.library-url", OtherServices::url);
  }

  static String barcode() {
    return "LIB-%06d".formatted(NEXT_BARCODE.incrementAndGet());
  }

  /** A book in the organisation's catalogue, as books answers. */
  static UUID book(UUID tenant, String format) {
    UUID id = Ids.newId();
    OtherServices.answer(
        "GET /v1/internal/books/" + id,
        200,
        "{\"id\": \"%s\", \"tenant_id\": \"%s\", \"formats\": [{\"format\": \"%s\"}]}"
            .formatted(id, tenant, format));
    return id;
  }

  /** An open branch, as library answers. */
  static UUID branch(UUID tenant) {
    UUID id = Ids.newId();
    OtherServices.answer(
        "GET /v1/internal/tenants/" + tenant + "/branches/" + id,
        200,
        "{\"id\": \"%s\", \"tenant_id\": \"%s\", \"name\": \"Main\"}".formatted(id, tenant));
    return id;
  }

  static String newCopy(UUID book, UUID branch, String barcode) {
    return "{\"book_id\": \"%s\", \"branch_id\": \"%s\", \"barcode\": \"%s\"}"
        .formatted(book, branch, barcode);
  }

  Answer add(Person staff, UUID book, UUID branch, String barcode) {
    return post("/v1/copies", staff, newCopy(book, branch, barcode));
  }
}

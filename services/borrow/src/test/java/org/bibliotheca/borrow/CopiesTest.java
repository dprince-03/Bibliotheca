package org.bibliotheca.borrow;

import static org.assertj.core.api.Assertions.assertThat;

import bibliotheca.borrow.v1.Events.CopyAvailabilityChanged;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.bibliotheca.platform.caller.Caller;
import org.bibliotheca.platform.caller.CallerContext;
import org.bibliotheca.platform.ids.Ids;
import org.bibliotheca.platform.testing.Answer;
import org.bibliotheca.platform.testing.OtherServices;
import org.bibliotheca.platform.testing.Person;
import org.bibliotheca.platform.testing.Topics;
import org.junit.jupiter.api.Test;

/** Copies on the shelves, and the counts search hears. */
class CopiesTest extends IntegrationTest {

  private final UUID library = Ids.newId();
  private final Person librarian = Person.staff(library, "librarian");
  private final UUID book = book(library, "print");
  private final UUID branch = branch(library);

  private Answer edit(Answer copy, UUID branch, String barcode, String status) {
    return call(
        "PUT",
        "/v1/copies/" + copy.text("id"),
        librarian,
        "{\"branch_id\": \"%s\", \"barcode\": \"%s\", \"status\": \"%s\"}"
            .formatted(branch, barcode, status),
        "If-Match",
        copy.etag());
  }

  /** The counts search heard for one branch, until there are this many. */
  private List<Integer> heard(UUID branch, int events) {
    List<Integer> counts = new ArrayList<>();
    Topics.seen(
        "borrow.copy.availability-changed.v1",
        CopyAvailabilityChanged::parseFrom,
        e -> {
          if (e.getBookId().equals(book.toString()) && e.getBranchId().equals(branch.toString())) {
            assertThat(e.getTenantId()).isEqualTo(library.toString());
            counts.add(e.getAvailable());
          }
          return counts.size() == events;
        });
    return counts;
  }

  @Test
  void aCopyIsAddedChangedMovedAndRemoved() {
    String code = barcode();
    Answer made = add(librarian, book, branch, code).expect(201);
    assertThat(made.raw().headers().firstValue("Location"))
        .hasValue("/v1/copies/" + made.text("id"));
    Answer read = get("/v1/copies/" + made.text("id"), librarian);
    assertThat(read.body()).isEqualTo(made.body());
    assertThat(read.text("status")).isEqualTo("available");
    assertThat(read.text("barcode")).isEqualTo(code);

    Answer damaged = edit(made, branch, code, "damaged").expect(200);
    Answer mended = edit(damaged, branch, code, "available").expect(200);
    UUID second = branch(library);
    Answer moved = edit(mended, second, code, "available").expect(200);
    assertThat(moved.text("branch_id")).isEqualTo(second.toString());

    String path = "/v1/copies/" + made.text("id");
    assertThat(call("DELETE", path, librarian, null).status()).isEqualTo(204);
    assertThat(get(path, librarian).status()).isEqualTo(404);
    assertThat(call("DELETE", path, librarian, null).status()).isEqualTo(404);
    add(librarian, book, branch, code).expect(201); // the barcode is free again

    assertThat(heard(branch, 5)).containsExactly(1, 0, 1, 0, 1);
    assertThat(heard(second, 2)).containsExactly(1, 0);
  }

  @Test
  void manyAddedAtOnceAreCountedInOrder() {
    List<Integer> statuses = atOnce(8, i -> add(librarian, book, branch, barcode()).status());
    assertThat(statuses).containsOnly(201);
    assertThat(heard(branch, 8)).containsExactly(1, 2, 3, 4, 5, 6, 7, 8);
  }

  @Test
  void aBarcodeIsOnceInAnOrganisation() {
    String code = barcode();
    List<Integer> statuses = atOnce(4, i -> add(librarian, book, branch, code).status());
    assertThat(statuses).containsOnlyOnce(201).containsOnly(201, 409);
    assertThat(add(librarian, book, branch, code).code()).isEqualTo("BARCODE_IN_USE");
    Answer other = add(librarian, book, branch, barcode()).expect(201);
    assertThat(edit(other, branch, code, "available").code()).isEqualTo("BARCODE_IN_USE");

    UUID elsewhere = Ids.newId();
    add(Person.staff(elsewhere, "manager"), book(elsewhere, "print"), branch(elsewhere), code)
        .expect(201);
  }

  @Test
  void theBookAndTheBranchMustBeTheirs() {
    UUID other = Ids.newId();
    assertThat(add(librarian, book(other, "print"), branch, barcode()).code())
        .isEqualTo("BOOK_NOT_FOUND");
    assertThat(add(librarian, Ids.newId(), branch, barcode()).code()).isEqualTo("BOOK_NOT_FOUND");
    assertThat(add(librarian, book(library, "ebook"), branch, barcode()).code())
        .isEqualTo("BOOK_NOT_PRINTED");
    assertThat(add(librarian, book, branch(other), barcode()).code()).isEqualTo("BRANCH_NOT_FOUND");
    Answer made = add(librarian, book, branch, barcode()).expect(201);
    assertThat(edit(made, branch(other), made.text("barcode"), "available").code())
        .isEqualTo("BRANCH_NOT_FOUND");
  }

  @Test
  void nothingIsAddedUnchecked() {
    UUID broken = Ids.newId();
    OtherServices.answer("GET /v1/internal/books/" + broken, 500, "{}");
    Answer refused = add(librarian, broken, branch, barcode());
    assertThat(refused.status()).isEqualTo(503);
    assertThat(refused.code()).isEqualTo("COPY_NOT_CHECKED");
  }

  @Test
  void onlyOneOfTwoEditsWins() {
    Answer made = add(librarian, book, branch, barcode()).expect(201);
    List<Integer> statuses =
        atOnce(6, i -> edit(made, branch, made.text("barcode"), "lost").status());
    assertThat(statuses).containsOnlyOnce(200).containsOnly(200, 412);
    assertThat(call("PUT", "/v1/copies/" + made.text("id"), librarian, "{}").status())
        .isEqualTo(428);
  }

  @Test
  void aCopyOnLoanIsLeftAlone() {
    Answer made = add(librarian, book, branch, barcode()).expect(201);
    for (String lending : List.of("reserved", "on_loan", "overdue")) {
      assertThat(edit(made, branch, made.text("barcode"), lending).code())
          .isEqualTo("STATUS_INVALID");
    }
    // Lending comes in slice 5, so the test puts it there itself.
    CallerContext.callAs(
        Caller.system(library),
        () ->
            transactions.execute(s ->
                jdbc.update(
                    "update copies set status = 'on_loan' where id = ?::uuid", made.text("id"))));
    assertThat(edit(made, branch, made.text("barcode"), "available").code())
        .isEqualTo("COPY_IN_USE");
    assertThat(call("DELETE", "/v1/copies/" + made.text("id"), librarian, null).code())
        .isEqualTo("COPY_IN_USE");
  }

  @Test
  void rolesAndOrganisationsAreKeptApart() {
    Answer made = add(librarian, book, branch, barcode()).expect(201);
    String path = "/v1/copies/" + made.text("id");
    Person teacher = Person.staff(library, "teacher");
    Person other = Person.staff(Ids.newId(), "library_owner");
    assertThat(get(path, teacher).status()).isEqualTo(200);
    assertThat(get(path, other).status()).isEqualTo(404);
    assertThat(get("/v1/copies", other).body().path("items")).isEmpty();
    assertThat(call("DELETE", path, other, null).status()).isEqualTo(404);
    for (Person p : List.of(teacher, Person.reader())) {
      assertThat(add(p, book, branch, barcode()).status()).isEqualTo(403);
      assertThat(call("DELETE", path, p, null).status()).isEqualTo(403);
    }
    assertThat(get("/v1/copies", Person.reader()).status()).isEqualTo(403);
    assertThat(get("/v1/copies", null).status()).isEqualTo(401);
    assertThat(visibleTo(library, "copies")).isEqualTo(1);
    assertThat(visibleTo(Ids.newId(), "copies")).isZero();
    assertThat(visibleTo(null, "copies")).isZero();
  }

  @Test
  void listsInPagesAndByFilter() {
    List<String> ids = new ArrayList<>();
    UUID second = branch(library);
    for (int i = 0; i < 5; i++) {
      ids.add(add(librarian, book, i < 2 ? second : branch, barcode()).expect(201).text("id"));
    }
    List<String> read = new ArrayList<>();
    String cursor = "";
    while (cursor != null) {
      Answer page = get("/v1/copies?limit=2" + cursor, librarian).expect(200);
      page.body().path("items").forEach(c -> read.add(c.path("id").asString()));
      cursor = page.text("next_cursor") == null ? null : "&cursor=" + page.text("next_cursor");
    }
    assertThat(read).containsExactlyElementsOf(ids.reversed());
    assertThat(count("branch_id=" + second)).isEqualTo(2);
    assertThat(count("book_id=" + Ids.newId())).isZero();
    assertThat(count("status=lost")).isZero();
    String one = get("/v1/copies/" + ids.getFirst(), librarian).text("barcode");
    assertThat(count("barcode=" + one)).isEqualTo(1);
    for (String bad : List.of("status=x", "limit=0", "cursor=x", "book_id=x", "barcode=")) {
      assertThat(get("/v1/copies?" + bad, librarian).status()).as(bad).isEqualTo(400);
    }
  }

  private int count(String query) {
    return get("/v1/copies?" + query, librarian).expect(200).body().path("items").size();
  }

  @Test
  void refusesWhatIsNotACopy() {
    for (String bad :
        List.of(
            "{}",
            newCopy(book, branch, ""),
            newCopy(book, branch, "a".repeat(65)),
            newCopy(book, branch, "caf\u00e9"),
            newCopy(book, branch, "a\\nb"),
            "{\"book_id\": \"" + book + "\", \"barcode\": \"1\"}",
            "{\"branch_id\": \"" + branch + "\", \"barcode\": \"1\"}")) {
      assertThat(post("/v1/copies", librarian, bad).status()).as(bad).isEqualTo(400);
    }
  }
}

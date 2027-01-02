package org.bibliotheca.borrow.application;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import org.bibliotheca.borrow.application.CopyStore.Copy;
import org.bibliotheca.borrow.application.CopyStore.Filter;
import org.bibliotheca.borrow.application.Neighbours.Found;
import org.bibliotheca.borrow.domain.Barcode;
import org.bibliotheca.borrow.domain.CopyStatus;
import org.bibliotheca.platform.ids.Ids;
import org.bibliotheca.platform.rules.InvalidValue;
import org.bibliotheca.platform.rules.Refused;
import org.bibliotheca.platform.security.Person;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/** The printed copies on an organisation's shelves (BOK-05). */
@Service
public class Copies {

  private final CopyStore store;
  private final Neighbours neighbours;
  private final BorrowEvents events;
  private final TransactionTemplate transactions;

  public Copies(
      CopyStore store,
      Neighbours neighbours,
      BorrowEvents events,
      TransactionTemplate transactions) {
    this.store = store;
    this.neighbours = neighbours;
    this.events = events;
    this.transactions = transactions;
  }

  public List<Copy> list(Person staff, Filter filter, UUID before, int limit) {
    staff.as(Roles.STAFF);
    return transactions.execute(status -> store.list(staff.tenantId(), filter, before, limit));
  }

  public Copy get(Person staff, UUID id) {
    staff.as(Roles.STAFF);
    return transactions.execute(status -> find(staff, id));
  }

  public Copy add(Person staff, UUID bookId, UUID branchId, Barcode barcode) {
    staff.as(Roles.SHELF_KEEPERS);
    UUID tenant = staff.tenantId();
    // Both at once: one after the other could take longer than the gateway waits.
    CompletableFuture<Found> branch =
        CompletableFuture.supplyAsync(
            () -> neighbours.branch(tenant, branchId), task -> Thread.ofVirtual().start(task));
    requireBook(neighbours.printedBook(tenant, bookId));
    requireBranch(branch.join());
    return unique(() -> {
      UUID id = Ids.newId();
      store.lockBook(tenant, bookId);
      store.create(tenant, id, bookId, branchId, barcode);
      tell(tenant, bookId, branchId);
      return find(staff, id);
    });
  }

  public Copy replace(
      Person staff, UUID id, int version, UUID branchId, Barcode barcode, CopyStatus status) {
    staff.as(Roles.SHELF_KEEPERS);
    if (!status.setByStaff()) {
      throw new InvalidValue(
          "STATUS_INVALID", "You can set available, lost or damaged. Lending sets the others.");
    }
    UUID tenant = staff.tenantId();
    if (!get(staff, id).branchId().equals(branchId)) {
      requireBranch(neighbours.branch(tenant, branchId));
    }
    return unique(() -> {
      Copy before = locked(staff, id);
      if (before.version() != version) {
        throw Refused.stale();
      }
      requireIdle(before);
      if (!store.replace(tenant, id, version, branchId, barcode, status)) {
        throw Refused.stale();
      }
      boolean moved = !before.branchId().equals(branchId);
      if (moved || before.status() != status) {
        tell(tenant, before.bookId(), branchId);
      }
      if (moved) {
        tell(tenant, before.bookId(), before.branchId());
      }
      return find(staff, id);
    });
  }

  /** Off the shelves for good. Its barcode can be used again. */
  public void remove(Person staff, UUID id) {
    staff.as(Roles.SHELF_KEEPERS);
    transactions.executeWithoutResult(status -> {
      Copy copy = locked(staff, id);
      requireIdle(copy);
      store.remove(staff.tenantId(), id);
      tell(staff.tenantId(), copy.bookId(), copy.branchId());
    });
  }

  /** The copy as it is once nobody else can change its book's copies. */
  private Copy locked(Person staff, UUID id) {
    store.lockBook(staff.tenantId(), find(staff, id).bookId()); // a copy's book never changes
    return find(staff, id);
  }

  private Copy find(Person staff, UUID id) {
    return store.find(staff.tenantId(), id).orElseThrow(Refused::notFound);
  }

  private void tell(UUID tenant, UUID bookId, UUID branchId) {
    events.availabilityChanged(tenant, bookId, branchId, store.available(tenant, bookId, branchId));
  }

  private static void requireIdle(Copy copy) {
    if (!copy.status().setByStaff()) {
      throw Refused.conflict("COPY_IN_USE", "It is reserved or on loan. Take it back first.");
    }
  }

  private static void requireBook(Found book) {
    switch (book) {
      case YES -> {}
      case NOT_PRINTED ->
          throw Refused.rule("BOOK_NOT_PRINTED", "Add a print format to the book first.");
      case NO -> throw Refused.rule("BOOK_NOT_FOUND", "Your catalogue has no such book.");
      case NO_ANSWER -> throw unchecked();
    }
  }

  private static void requireBranch(Found branch) {
    switch (branch) {
      case YES -> {}
      case NO_ANSWER -> throw unchecked();
      default -> throw Refused.rule("BRANCH_NOT_FOUND", "You have no such open branch.");
    }
  }

  private static Refused unchecked() {
    return Refused.unavailable(
        "COPY_NOT_CHECKED", "The book or the branch could not be checked. Try again.");
  }

  private Copy unique(Supplier<Copy> change) {
    try {
      return transactions.execute(status -> change.get());
    } catch (DuplicateKeyException e) {
      throw Refused.conflict("BARCODE_IN_USE", "Another of your copies has this barcode.");
    }
  }
}

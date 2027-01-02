package org.bibliotheca.library.application;

import java.util.List;
import java.util.UUID;
import org.bibliotheca.library.application.ApplicationStore.SavedBranch;
import org.bibliotheca.library.application.BranchStore.Versioned;
import org.bibliotheca.library.application.Refused.Kind;
import org.bibliotheca.library.domain.BranchDetails;
import org.bibliotheca.platform.ids.Ids;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/** An organisation's branches (LIB-07). */
@Service
public class Branches {

  static final int MAX_BRANCHES = 1000;

  private final BranchStore store;
  private final LibraryEvents events;
  private final TransactionTemplate transactions;

  public Branches(BranchStore store, LibraryEvents events, TransactionTemplate transactions) {
    this.store = store;
    this.events = events;
    this.transactions = transactions;
  }

  public List<SavedBranch> list(Staff staff, UUID after, int limit) {
    staff.any();
    return transactions.execute(status -> store.list(staff.tenantId(), after, limit));
  }

  public Versioned get(Staff staff, UUID id) {
    staff.any();
    return transactions.execute(status -> find(staff, id));
  }

  public Versioned create(Staff staff, BranchDetails details) {
    staff.manager();
    details.requireComplete();
    return transactions.execute(status -> {
      store.lock(staff.tenantId());
      if (store.count(staff.tenantId()) >= MAX_BRANCHES) {
        throw new Refused(
            Kind.RULE, "TOO_MANY_BRANCHES", "You have " + MAX_BRANCHES + " branches already.");
      }
      UUID id = Ids.newId();
      store.create(staff.tenantId(), id, details);
      events.tenantChanged(staff.tenantId());
      return find(staff, id);
    });
  }

  public Versioned replace(Staff staff, UUID id, int version, BranchDetails details) {
    staff.manager();
    details.requireComplete();
    return transactions.execute(status -> {
      find(staff, id);
      if (!store.replace(staff.tenantId(), id, version, details)) {
        throw Refused.stale();
      }
      events.tenantChanged(staff.tenantId());
      return find(staff, id);
    });
  }

  public void close(Staff staff, UUID id) {
    staff.manager();
    transactions.executeWithoutResult(status -> {
      store.lock(staff.tenantId());
      find(staff, id);
      if (store.count(staff.tenantId()) == 1) {
        throw new Refused(Kind.RULE, "LAST_BRANCH", "The last branch cannot be closed.");
      }
      store.close(staff.tenantId(), id);
      events.tenantChanged(staff.tenantId());
    });
  }

  private Versioned find(Staff staff, UUID id) {
    return store.find(staff.tenantId(), id).orElseThrow(Refused::notFound);
  }
}

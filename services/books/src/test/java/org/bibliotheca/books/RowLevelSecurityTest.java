package org.bibliotheca.books;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;
import org.bibliotheca.platform.caller.Caller;
import org.bibliotheca.platform.ids.Ids;
import org.bibliotheca.platform.testing.Person;
import org.junit.jupiter.api.Test;

/** The database itself keeps catalogues apart, whatever the code asks for. */
class RowLevelSecurityTest extends IntegrationTest {

  @Test
  void aTenantSeesOnlyItsOwnAndNobodySeesNothing() {
    UUID tenant = Ids.newId();
    published(Person.staff(tenant, "librarian"), form("Mine", isbn()));
    published(Person.staff(Ids.newId(), "librarian"), form("Other", isbn()));
    for (String table : List.of("books", "book_formats", "book_contributors", "book_rights")) {
      assertThat(visibleTo(tenant, table)).as(table).isEqualTo(1);
      assertThat(visible(Caller.account(Ids.newId(), null), table)).as(table).isZero();
      assertThat(visibleTo(null, table)).as(table).isZero();
    }
  }
}

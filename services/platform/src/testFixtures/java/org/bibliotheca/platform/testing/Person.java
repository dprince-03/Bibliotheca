package org.bibliotheca.platform.testing;

import java.util.List;
import java.util.UUID;
import org.bibliotheca.platform.ids.Ids;

/** Who a test's request is from, as auth's tokens say it. */
public record Person(UUID account, UUID tenant, List<String> roles) {

  public static Person reader() {
    return new Person(Ids.newId(), null, List.of());
  }

  public static Person staff(UUID tenant, String... roles) {
    return new Person(Ids.newId(), tenant, List.of(roles));
  }
}

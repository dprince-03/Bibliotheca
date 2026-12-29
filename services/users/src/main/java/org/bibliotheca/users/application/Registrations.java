package org.bibliotheca.users.application;

import java.util.UUID;
import org.springframework.stereotype.Service;

/** {@code auth.account.registered.v1}: the person exists from sign-up. */
@Service
public class Registrations {

  private final People people;

  public Registrations(People people) {
    this.people = people;
  }

  /** Runs inside the event handler's transaction; a repeat or a late event changes nothing. */
  public void registered(UUID accountId) {
    people.create(accountId);
  }
}

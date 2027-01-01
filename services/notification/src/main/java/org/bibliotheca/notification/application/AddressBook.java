package org.bibliotheca.notification.application;

import java.util.Optional;
import java.util.UUID;

/** People's email addresses, which only auth keeps (ADR 0023). Asked each time, never stored. */
public interface AddressBook {

  /**
   * @param verified whether the person proved the address is theirs
   */
  record Address(String email, boolean verified) {

    /** The address stays out of logs. */
    @Override
    public String toString() {
      return "Address[verified=" + verified + "]";
    }
  }

  /**
   * @return empty if there is no such account, such as one that was deleted
   * @throws AddressBookUnavailable if auth could not be asked; try again later
   */
  Optional<Address> of(UUID accountId);

  /** auth did not answer, or refused. */
  final class AddressBookUnavailable extends RuntimeException {
    public AddressBookUnavailable(String why, Throwable cause) {
      super("auth gave no address: " + why, cause);
    }
  }
}

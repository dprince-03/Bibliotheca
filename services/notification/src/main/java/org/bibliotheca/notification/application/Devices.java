package org.bibliotheca.notification.application;

import java.util.List;
import java.util.UUID;
import org.bibliotheca.notification.domain.Device;

/** The store of push devices. */
public interface Devices {

  /**
   * Saves the device. It belongs to the account that registered last: when someone else signs in on
   * a shared phone, the person before stops getting messages on it. Past {@link #MAX} devices the
   * one unused longest goes.
   */
  void register(Device device);

  /** An account keeps the ones it used last (proposed 2027-01-01); nobody has this many phones. */
  int MAX = 20;

  List<Device> of(UUID accountId);

  /**
   * @return false if the account has no such device
   */
  boolean remove(UUID accountId, UUID deviceId);

  void erase(UUID accountId);
}

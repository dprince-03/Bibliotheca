package org.bibliotheca.notification.application;

import java.util.List;
import java.util.UUID;
import org.bibliotheca.notification.domain.Device;

/** The store of push devices. */
public interface Devices {

  /**
   * Saves the device. It belongs to the account that registered last: when someone else signs in on
   * a shared phone, the person before stops getting messages on it.
   */
  void register(Device device);

  List<Device> of(UUID accountId);

  /**
   * @return false if the account has no such device
   */
  boolean remove(UUID accountId, UUID deviceId);

  void erase(UUID accountId);
}

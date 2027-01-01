package org.bibliotheca.notification.config;

import org.bibliotheca.notification.application.AddressBook;
import org.bibliotheca.notification.infrastructure.AuthAddressBook;
import org.bibliotheca.platform.calls.ServiceCalls;
import org.bibliotheca.platform.calls.ServiceCallsProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** How notification reaches auth. */
@Configuration(proxyBeanMethods = false)
class AddressBookConfig {

  /**
   * @throws IllegalStateException without a secret: every email would fail, so better not to start
   */
  @Bean
  AddressBook addressBook(ServiceCalls calls, ServiceCallsProperties properties) {
    if (properties.secret().isBlank()) {
      throw new IllegalStateException(
          "SERVICE_SECRET must be set: auth gives no address without it (ADR 0024)");
    }
    return new AuthAddressBook(calls, properties.authUrl());
  }
}

package org.bibliotheca.store;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point of the store service: baskets, checkout saga, orders per seller, licence sales,
 * splits, discounts (B3).
 */
@SpringBootApplication
public class StoreApplication {

  public static void main(String[] args) {
    SpringApplication.run(StoreApplication.class, args);
  }
}

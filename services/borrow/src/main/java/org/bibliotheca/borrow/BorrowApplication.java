package org.bibliotheca.borrow;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point of the borrow service: copies, reservations, loans, renewals, fines, digital access,
 * licence seats and queues.
 */
@SpringBootApplication
public class BorrowApplication {

  public static void main(String[] args) {
    SpringApplication.run(BorrowApplication.class, args);
  }
}

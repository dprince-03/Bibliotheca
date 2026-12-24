package org.bibliotheca.authors;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point of the authors service: author tenants, profiles, pen names, identity check results,
 * claims.
 */
@SpringBootApplication
public class AuthorsApplication {

  public static void main(String[] args) {
    SpringApplication.run(AuthorsApplication.class, args);
  }
}

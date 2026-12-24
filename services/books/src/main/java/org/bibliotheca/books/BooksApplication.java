package org.bibliotheca.books;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point of the books service: books, formats, contributors, rights, approvals, reviews and
 * ratings.
 */
@SpringBootApplication
public class BooksApplication {

  public static void main(String[] args) {
    SpringApplication.run(BooksApplication.class, args);
  }
}

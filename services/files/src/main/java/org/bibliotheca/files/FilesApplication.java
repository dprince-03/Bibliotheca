package org.bibliotheca.files;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point of the files service: file records, uploads, checks, short-lived links, LCP licences.
 */
@SpringBootApplication
public class FilesApplication {

  public static void main(String[] args) {
    SpringApplication.run(FilesApplication.class, args);
  }
}

package org.bibliotheca.reading;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Entry point of the reading service: reading progress, sync, daily summaries. */
@SpringBootApplication
public class ReadingApplication {

  public static void main(String[] args) {
    SpringApplication.run(ReadingApplication.class, args);
  }
}

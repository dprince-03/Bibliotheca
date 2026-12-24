package org.bibliotheca.awards;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Entry point of the awards service: goals, streaks, badges, challenges. */
@SpringBootApplication
public class AwardsApplication {

  public static void main(String[] args) {
    SpringApplication.run(AwardsApplication.class, args);
  }
}

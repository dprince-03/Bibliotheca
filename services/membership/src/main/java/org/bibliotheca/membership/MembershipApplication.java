package org.bibliotheca.membership;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point of the membership service: library membership plans, members, renewals, membership
 * cards, sponsored groups (B3).
 */
@SpringBootApplication
public class MembershipApplication {

  public static void main(String[] args) {
    SpringApplication.run(MembershipApplication.class, args);
  }
}

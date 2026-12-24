package org.bibliotheca.marketing;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Entry point of the marketing service: campaigns, promotions, paid placements. */
@SpringBootApplication
public class MarketingApplication {

  public static void main(String[] args) {
    SpringApplication.run(MarketingApplication.class, args);
  }
}

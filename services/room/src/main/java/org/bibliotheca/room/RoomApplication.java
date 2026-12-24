package org.bibliotheca.room;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Entry point of the room service: book clubs, schedules, chapter discussions, spoiler hiding. */
@SpringBootApplication
public class RoomApplication {

  public static void main(String[] args) {
    SpringApplication.run(RoomApplication.class, args);
  }
}

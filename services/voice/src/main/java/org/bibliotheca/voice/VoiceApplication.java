package org.bibliotheca.voice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point of the voice service: voice calls (separate from video so one failing doesn't stop
 * the other).
 */
@SpringBootApplication
public class VoiceApplication {

  public static void main(String[] args) {
    SpringApplication.run(VoiceApplication.class, args);
  }
}

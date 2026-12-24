package org.bibliotheca.video;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Entry point of the video service: video calls and live events (through a media server). */
@SpringBootApplication
public class VideoApplication {

  public static void main(String[] args) {
    SpringApplication.run(VideoApplication.class, args);
  }
}

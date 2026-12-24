package org.bibliotheca.classroom;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point of the classroom service: levels, classes, enrolments, assignments, materials, school
 * rules, transfers, graduation, school reports.
 */
@SpringBootApplication
public class ClassroomApplication {

  public static void main(String[] args) {
    SpringApplication.run(ClassroomApplication.class, args);
  }
}

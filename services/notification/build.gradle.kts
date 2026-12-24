// notification: Who, which channel, when; preferences, quiet hours, in-app inbox, push.
plugins {
  java
  id("org.springframework.boot") version "4.2.1"
  id("io.spring.dependency-management") version "1.1.7"
  id("com.diffplug.spotless") version "8.12.0"
}

group = "org.bibliotheca"

repositories { mavenCentral() }

// Java 21 is the floor (docs/CODING_STANDARDS.md); any newer JDK can build it.
tasks.withType<JavaCompile> { options.release = 21 }

tasks.jar { enabled = false } // one jar in build/libs for the Dockerfile

dependencies {
  implementation("org.springframework.boot:spring-boot-starter-webmvc")
  implementation("org.springframework.boot:spring-boot-starter-actuator")
  implementation("org.springframework.boot:spring-boot-starter-validation")
  implementation("org.springframework.boot:spring-boot-starter-data-mongodb")
  runtimeOnly("io.micrometer:micrometer-registry-prometheus")

  testImplementation("org.springframework.boot:spring-boot-starter-test")
  testImplementation("org.springframework.boot:spring-boot-testcontainers")
  testImplementation("org.testcontainers:testcontainers-junit-jupiter")
  testImplementation("org.testcontainers:testcontainers-mongodb")
  testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test { useJUnitPlatform() }

spotless {
  java { googleJavaFormat() }
  kotlinGradle { ktfmt() }
}

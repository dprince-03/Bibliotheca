// platform: the shared Java library for services (ADR 0020). Plumbing only:
// no business rules, no domain types, no contract messages.
plugins {
  `java-library`
  `java-test-fixtures`
  `maven-publish`
  id("io.spring.dependency-management") version "1.1.7"
  id("com.diffplug.spotless") version "8.12.0"
}

group = "org.bibliotheca"

version = "0.1.0"

repositories { mavenCentral() }

java { withSourcesJar() }

// Java 21 is the floor (docs/CODING_STANDARDS.md); any newer JDK can build it.
tasks.withType<JavaCompile> { options.release = 21 }

dependencyManagement {
  imports { mavenBom("org.springframework.boot:spring-boot-dependencies:4.2.1") }
}

dependencies {
  api("org.springframework.boot:spring-boot-autoconfigure")
  implementation("io.opentelemetry:opentelemetry-api")

  // Each part switches on only when the service has the matching starter.
  compileOnly("org.springframework.boot:spring-boot-starter-webmvc")
  compileOnly("org.springframework.boot:spring-boot-starter-security-oauth2-resource-server")
  compileOnly("org.springframework.boot:spring-boot-starter-jdbc")
  compileOnly("org.springframework.boot:spring-boot-starter-flyway")
  compileOnly("org.springframework.boot:spring-boot-starter-kafka")
  compileOnly("org.springframework.boot:spring-boot-starter-validation")
  compileOnly("io.micrometer:micrometer-core")

  // The test kit: what every service's integration tests need.
  testFixturesApi("org.springframework.boot:spring-boot-starter-test")
  testFixturesApi("org.testcontainers:testcontainers-postgresql")
  testFixturesApi("org.testcontainers:testcontainers-kafka")
  testFixturesApi("org.apache.kafka:kafka-clients")
  testFixturesCompileOnly(
      "org.springframework.boot:spring-boot-starter-jdbc",
  ) // Mongo services have none
  testFixturesImplementation("org.springframework.boot:spring-boot-starter-webmvc")
  testFixturesImplementation(
      "org.springframework.boot:spring-boot-starter-security-oauth2-resource-server",
  )

  testImplementation("org.springframework.boot:spring-boot-starter-webmvc")
  testImplementation("org.springframework.boot:spring-boot-starter-security-oauth2-resource-server")
  testImplementation("org.springframework.boot:spring-boot-starter-jdbc")
  testImplementation("org.springframework.boot:spring-boot-starter-flyway")
  testImplementation("org.springframework.boot:spring-boot-starter-kafka")
  testImplementation("org.springframework.boot:spring-boot-starter-validation")
  testImplementation("org.springframework.boot:spring-boot-starter-actuator")
  testImplementation("org.springframework.boot:spring-boot-starter-test")
  testImplementation("com.google.protobuf:protobuf-java")
  testImplementation("org.springframework.boot:spring-boot-testcontainers")
  testImplementation("org.flywaydb:flyway-database-postgresql")
  testImplementation("org.testcontainers:testcontainers-junit-jupiter")
  testImplementation("org.testcontainers:testcontainers-postgresql")
  testImplementation("org.testcontainers:testcontainers-kafka")
  testRuntimeOnly("org.postgresql:postgresql")
  testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test { useJUnitPlatform() }

// Published to GitHub Packages (proposed, ADR 0020). Services pin a version.
publishing {
  publications {
    create<MavenPublication>("library") {
      from(components["java"])
      // Versions come from the Spring Boot BOM: publish the ones resolved here.
      versionMapping {
        usage("java-api") { fromResolutionOf("runtimeClasspath") }
        usage("java-runtime") { fromResolutionResult() }
      }
    }
  }
  repositories {
    maven {
      name = "GitHubPackages"
      url =
          uri(
              "https://maven.pkg.github.com/" +
                  (System.getenv("GITHUB_REPOSITORY") ?: "dprince-03/Bibliotheca"),
          )
      credentials {
        username = System.getenv("GITHUB_ACTOR")
        password = System.getenv("GITHUB_TOKEN")
      }
    }
  }
}

spotless {
  java { googleJavaFormat() }
  kotlinGradle { ktfmt() }
}

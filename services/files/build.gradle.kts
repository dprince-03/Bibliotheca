// files: File records, uploads, checks, short-lived links, LCP licences.
plugins {
  java
  id("org.springframework.boot") version "4.2.1"
  id("io.spring.dependency-management") version "1.1.7"
  id("com.diffplug.spotless") version "8.12.0"
  id("com.google.protobuf") version "0.10.1"
}

group = "org.bibliotheca"

repositories {
  mavenCentral()
  // The platform library (ADR 0020): from `make publish-local` on this machine, else from
  // GitHub Packages, which needs GITHUB_ACTOR and a GITHUB_TOKEN that can read packages.
  mavenLocal { content { includeGroup("org.bibliotheca") } }
  maven {
    url =
        uri(
            "https://maven.pkg.github.com/" +
                (System.getenv("GITHUB_REPOSITORY") ?: "dprince-03/Bibliotheca"),
        )
    content { includeGroup("org.bibliotheca") }
    credentials {
      username = System.getenv("GITHUB_ACTOR")
      password = System.getenv("GITHUB_TOKEN")
    }
  }
}

// Java 21 is the floor (docs/CODING_STANDARDS.md); any newer JDK can build it.
tasks.withType<JavaCompile> { options.release = 21 }

tasks.jar { enabled = false } // one jar in build/libs for the Dockerfile

dependencies {
  implementation("org.bibliotheca:platform:0.1.0")
  implementation("org.springframework.boot:spring-boot-starter-webmvc")
  implementation("org.springframework.boot:spring-boot-starter-actuator")
  implementation("org.springframework.boot:spring-boot-starter-validation")
  implementation("org.springframework.boot:spring-boot-starter-security-oauth2-resource-server")
  implementation("org.springframework.boot:spring-boot-starter-jdbc")
  implementation("org.springframework.boot:spring-boot-starter-flyway")
  implementation("org.springframework.boot:spring-boot-starter-kafka")
  implementation("org.springframework.boot:spring-boot-starter-rabbitmq")
  implementation(platform("software.amazon.awssdk:bom:2.61.10"))
  implementation("software.amazon.awssdk:s3") { // any S3-compatible storage (ADR 0015)
    exclude(group = "software.amazon.awssdk", module = "netty-nio-client")
    exclude(group = "software.amazon.awssdk", module = "apache-client")
    exclude(group = "software.amazon.awssdk", module = "apache5-client")
  }
  implementation("software.amazon.awssdk:url-connection-client")
  implementation("org.flywaydb:flyway-database-postgresql")
  implementation("com.google.protobuf:protobuf-java")
  runtimeOnly("org.postgresql:postgresql")
  runtimeOnly("io.micrometer:micrometer-registry-prometheus")

  testImplementation("org.springframework.boot:spring-boot-starter-test")
  testImplementation("org.springframework.boot:spring-boot-testcontainers")
  testImplementation("org.awaitility:awaitility")
  testImplementation("org.testcontainers:testcontainers-junit-jupiter")
  testImplementation("org.testcontainers:testcontainers-postgresql")
  testImplementation("org.testcontainers:testcontainers-kafka")
  testImplementation("org.testcontainers:testcontainers-rabbitmq")
  testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

// Java classes for the messages this service uses, generated from contracts/ (ADR 0010).
protobuf { protoc { artifact = "com.google.protobuf:protoc:4.36.2" } }

// Only the packages this service uses: copied first, because protoc compiles every file it is
// given.
val contractProtos =
    tasks.register<Sync>("contractProtos") {
      from("../../contracts/proto") {
        include(
            "bibliotheca/common/v1/**",
            "bibliotheca/audit/v1/**",
            "bibliotheca/files/v1/**",
            "bibliotheca/users/v1/**",
        )
      }
      into(layout.buildDirectory.dir("contract-protos"))
    }

sourceSets { main { proto { srcDir(contractProtos) } } }

tasks.test { useJUnitPlatform() }

spotless {
  java {
    target("src/**/*.java")
    googleJavaFormat()
  }
  kotlinGradle { ktfmt() }
}

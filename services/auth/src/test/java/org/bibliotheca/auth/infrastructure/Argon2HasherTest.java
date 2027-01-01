package org.bibliotheca.auth.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.bibliotheca.platform.problem.ProblemException;
import org.junit.jupiter.api.Test;

class Argon2HasherTest {

  @Test
  void hashesAtOnceFitInAQuarterOfTheHeapAndOnTheProcessors() {
    assertThat(Argon2Hasher.room(256L << 20, 8)).as("256 MB holds 3").isEqualTo(3);
    assertThat(Argon2Hasher.room(4L << 30, 2)).as("2 processors").isEqualTo(2);
    assertThat(Argon2Hasher.room(32L << 20, 1)).as("never none").isEqualTo(1);
  }

  @Test
  void refusesWorkThatWaitedTooLong() throws Exception {
    Argon2Hasher hasher = new Argon2Hasher();
    int room =
        Argon2Hasher.room(
            Runtime.getRuntime().maxMemory(), Runtime.getRuntime().availableProcessors());
    CountDownLatch full = new CountDownLatch(room);
    CountDownLatch done = new CountDownLatch(1);
    try (ExecutorService pool = Executors.newVirtualThreadPerTaskExecutor()) {
      for (int i = 0; i < room; i++) {
        pool.execute(() ->
            hasher.whenThereIsRoom(() -> {
              full.countDown();
              try {
                return done.await(30, java.util.concurrent.TimeUnit.SECONDS);
              } catch (InterruptedException e) {
                return false;
              }
            }));
      }
      full.await();

      assertThatThrownBy(() -> hasher.whenThereIsRoom(() -> "never"))
          .isInstanceOfSatisfying(
              ProblemException.class, e -> assertThat(e.status()).isEqualTo(503));
      done.countDown();
    }
    assertThat(hasher.whenThereIsRoom(() -> "room again")).isEqualTo("room again");
  }
}

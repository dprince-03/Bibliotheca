package org.bibliotheca.auth.infrastructure;

import java.time.Duration;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import org.bibliotheca.auth.application.PasswordHasher;
import org.bibliotheca.platform.problem.ProblemException;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Argon2id with OWASP's first recommended settings: 19 MiB of memory, 2 passes, 1 thread. The
 * settings are stored in each hash, so they can be raised later and old hashes still match.
 */
@Component
class Argon2Hasher implements PasswordHasher {

  private static final int MEMORY_KIB = 19 * 1024;

  /** Less than the gateway waits for an answer, so the person gets a clear one. */
  private static final Duration PATIENCE = Duration.ofSeconds(1);

  private final Argon2PasswordEncoder encoder = new Argon2PasswordEncoder(16, 32, 1, MEMORY_KIB, 2);
  private final Semaphore room =
      new Semaphore(
          room(Runtime.getRuntime().maxMemory(), Runtime.getRuntime().availableProcessors()));

  /** Hashes at once: a quarter of the heap at most, and never more than there are processors. */
  static int room(long heapBytes, int processors) {
    long fits = heapBytes / 4 / (MEMORY_KIB * 1024L);
    return (int) Math.max(1, Math.min(processors, fits));
  }

  @Override
  public <T> T whenThereIsRoom(Supplier<T> work) {
    boolean entered = false;
    try {
      entered = room.tryAcquire(PATIENCE.toMillis(), TimeUnit.MILLISECONDS);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
    if (!entered) {
      throw new ProblemException(
          503, "TOO_BUSY", "Too busy", "Too many people are signing in. Try again in a moment.");
    }
    try {
      return work.get();
    } finally {
      room.release();
    }
  }

  @Override
  public String hash(String password) {
    return encoder.encode(password);
  }

  @Override
  public boolean matches(String password, String hash) {
    return encoder.matches(password, hash);
  }
}

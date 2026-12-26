package org.bibliotheca.platform.caller;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * The caller of the work on this thread. The token check sets it for each request and event
 * consumers set it from the envelope; database transactions read it for row-level security.
 *
 * <p>Services read the caller from here, never from the gateway's {@code x-account-id} headers.
 */
public final class CallerContext {

  private static final ThreadLocal<Caller> CURRENT = new ThreadLocal<>();

  private CallerContext() {}

  public static Optional<Caller> current() {
    return Optional.ofNullable(CURRENT.get());
  }

  /** Sets the caller until the returned scope is closed, then puts back the previous one. */
  public static Scope open(Caller caller) {
    Caller previous = CURRENT.get();
    CURRENT.set(caller);
    return () -> {
      if (previous == null) {
        CURRENT.remove();
      } else {
        CURRENT.set(previous);
      }
    };
  }

  public static <T> T callAs(Caller caller, Supplier<T> work) {
    try (Scope ignored = open(caller)) {
      return work.get();
    }
  }

  public static void runAs(Caller caller, Runnable work) {
    try (Scope ignored = open(caller)) {
      work.run();
    }
  }

  /** Ends a caller set with {@link #open(Caller)}. */
  @FunctionalInterface
  public interface Scope extends AutoCloseable {
    @Override
    void close();
  }
}

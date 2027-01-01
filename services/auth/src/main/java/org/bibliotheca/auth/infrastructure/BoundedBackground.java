package org.bibliotheca.auth.infrastructure;

import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import org.bibliotheca.auth.application.Background;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * A few threads and a short queue. When the queue is full the work is dropped, so a flood of
 * requests cannot fill the memory; the person asks for their link again.
 */
public final class BoundedBackground implements Background, AutoCloseable {

  private static final Logger log = LoggerFactory.getLogger(BoundedBackground.class);

  private final ThreadPoolExecutor executor;

  public BoundedBackground(int threads, int queued) {
    executor =
        new ThreadPoolExecutor(
            threads, threads, 0, TimeUnit.SECONDS, new LinkedBlockingQueue<>(queued));
  }

  @Override
  public void run(Runnable work) {
    try {
      executor.execute(() -> safely(work));
    } catch (RejectedExecutionException e) {
      log.warn("A request for a link was dropped: too many are waiting");
    }
  }

  /** The type of the error only: its message could hold an address. */
  private static void safely(Runnable work) {
    try {
      work.run();
    } catch (RuntimeException e) {
      log.error("A request for a link failed: {}", e.getClass().getName());
    }
  }

  /** Finishes what is waiting. */
  @Override
  public void close() {
    executor.close();
  }
}

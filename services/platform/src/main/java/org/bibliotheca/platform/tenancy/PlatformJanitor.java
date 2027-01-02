package org.bibliotheca.platform.tenancy;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.SmartLifecycle;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Removes old rows from the library's tables once an hour: sent outbox rows after 7 days,
 * idempotency keys after 24 hours, and processed event IDs after 35 days, longer than Kafka keeps
 * any event (30 days at most).
 */
public final class PlatformJanitor implements SmartLifecycle {

  private static final Logger log = LoggerFactory.getLogger(PlatformJanitor.class);

  private final JdbcTemplate jdbc;
  private ScheduledExecutorService executor;

  public PlatformJanitor(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  public void cleanUp() {
    jdbc.update("delete from platform_outbox where sent_at < now() - interval '7 days'");
    jdbc.update(
        "delete from platform_processed_events where processed_at < now() - interval '35 days'");
    jdbc.update(
        "delete from platform_idempotency_keys where created_at < now() - interval '24 hours'");
  }

  private void cleanUpSafely() {
    try {
      cleanUp();
    } catch (RuntimeException e) {
      log.warn("Platform clean-up failed, will retry: {}", e.getClass().getName());
    }
  }

  @Override
  public void start() {
    executor =
        Executors.newSingleThreadScheduledExecutor(
            runnable -> Thread.ofPlatform().name("platform-janitor").daemon().unstarted(runnable));
    executor.scheduleWithFixedDelay(this::cleanUpSafely, 1, 60, TimeUnit.MINUTES);
  }

  @Override
  public void stop() {
    if (executor != null) {
      executor.shutdownNow();
      executor = null;
    }
  }

  @Override
  public boolean isRunning() {
    return executor != null;
  }
}

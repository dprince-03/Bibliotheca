package org.bibliotheca.platform.events;

import org.bibliotheca.platform.caller.Caller;
import org.bibliotheca.platform.caller.CallerContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Handles each event once, however often it arrives (docs/EVENTS_AND_JOBS.md, rule 4). The event ID
 * is recorded in the same transaction as the handler's changes, so a crash either keeps both or
 * neither.
 */
public final class ProcessedEvents {

  private final JdbcTemplate jdbc;
  private final TransactionTemplate transactions;

  public ProcessedEvents(JdbcTemplate jdbc, TransactionTemplate transactions) {
    this.jdbc = jdbc;
    this.transactions = transactions;
  }

  /**
   * Runs the handler in a transaction, as the event's tenant, unless this consumer has already
   * handled the event. If the handler throws, nothing is recorded and the event can be retried.
   *
   * @param consumer a stable name for this listener, such as {@code users.on-account-registered}
   * @param message the raw Protobuf message, with its envelope in field 1
   * @return true if the handler ran, false if the event was a repeat
   */
  public boolean handleOnce(String consumer, byte[] message, Runnable handler) {
    if (consumer == null || consumer.isBlank()) {
      throw new IllegalArgumentException("consumer must be named");
    }
    EventEnvelope envelope = EventEnvelope.read(message);
    Caller caller = Caller.system(envelope.tenantId().orElse(null));
    return CallerContext.callAs(
        caller,
        () ->
            Boolean.TRUE.equals(
                transactions.execute(status -> {
                  int recorded =
                      jdbc.update(
                          "insert into platform_processed_events (consumer, event_id)"
                              + " values (?, ?) on conflict do nothing",
                          consumer,
                          envelope.eventId());
                  if (recorded == 0) {
                    return false;
                  }
                  handler.run();
                  return true;
                })));
  }
}

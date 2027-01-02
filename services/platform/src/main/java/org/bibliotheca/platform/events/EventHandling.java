package org.bibliotheca.platform.events;

import io.micrometer.core.instrument.MeterRegistry;
import java.io.IOException;
import java.util.function.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * What every Kafka listener does with a message: read it, and handle it once.
 *
 * <p>A message that cannot be read is its producer's bug. Trying again cannot fix it, so it is
 * counted in {@code bibliotheca.events.rejected} for an alert and skipped. Any other failure is
 * thrown, so the message comes again until it succeeds.
 */
public final class EventHandling {

  private static final Logger log = LoggerFactory.getLogger(EventHandling.class);

  /** Reads a message; such as a generated Protobuf class's {@code parseFrom}, and its IDs. */
  @FunctionalInterface
  public interface Reader<T> {
    T read(byte[] message) throws IOException;
  }

  private final ProcessedEvents processed;
  private final MeterRegistry meters;

  public EventHandling(ProcessedEvents processed, MeterRegistry meters) {
    this.processed = processed;
    this.meters = meters;
  }

  /**
   * @param consumer a stable name, such as {@code borrow.on-book-withdrawn}
   * @param reader throws IOException or IllegalArgumentException for a message it cannot use
   * @param handler runs in a transaction, as the event's tenant
   */
  public <T> void handle(
      String consumer,
      ConsumerRecord<String, byte[]> message,
      Reader<T> reader,
      Consumer<T> handler) {
    T event;
    try {
      EventEnvelope.read(message.value()); // checked here, so handleOnce cannot refuse it
      event = reader.read(message.value());
    } catch (IllegalArgumentException | IOException e) {
      meters.counter("bibliotheca.events.rejected", "consumer", consumer).increment();
      // Where it is; never its content.
      log.warn(
          "Skipped an event at {}-{}@{}: {}",
          message.topic(),
          message.partition(),
          message.offset(),
          e.getClass().getSimpleName());
      return;
    }
    processed.handleOnce(consumer, message.value(), () -> handler.accept(event));
  }
}

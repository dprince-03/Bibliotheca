package org.bibliotheca.audit.infrastructure;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.bibliotheca.audit.application.AuditLog;
import org.bibliotheca.audit.domain.InvalidAuditRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Records every audit.action.recorded.v1 event. The record's ID is the event ID, so a repeat
 * delivery adds nothing and no processed-events row is needed.
 */
@Component
class ActionRecordedListener {

  static final String TOPIC = "audit.action.recorded.v1";
  private static final Logger log = LoggerFactory.getLogger(ActionRecordedListener.class);

  private final AuditLog auditLog;
  private final Counter rejected;

  ActionRecordedListener(AuditLog auditLog, MeterRegistry meters) {
    this.auditLog = auditLog;
    this.rejected =
        Counter.builder("audit.events.rejected")
            .description("audit.action.recorded.v1 events that break a rule and were not kept")
            .register(meters);
  }

  /**
   * A message that breaks a rule is a producer's bug: retrying cannot fix it, so it is logged,
   * counted for an alert, and skipped. Any other failure, such as the database being down, is
   * thrown so the event is delivered again (KafkaConfig).
   */
  @KafkaListener(topics = TOPIC)
  void on(ConsumerRecord<String, byte[]> message) {
    try {
      auditLog.record(ActionRecordedMessages.read(message.value()));
    } catch (InvalidAuditRecord e) {
      rejected.increment();
      // Where it is and which rule it broke; never its content.
      log.warn(
          "Skipped an audit event at {}-{}@{}: {}",
          message.topic(),
          message.partition(),
          message.offset(),
          e.getMessage());
    }
  }
}

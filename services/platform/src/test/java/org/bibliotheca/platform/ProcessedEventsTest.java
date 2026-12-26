package org.bibliotheca.platform;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;
import org.bibliotheca.platform.events.ProcessedEvents;
import org.bibliotheca.platform.ids.Ids;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

/** Each consumer handles an event once, as the event's tenant (docs/EVENTS_AND_JOBS.md). */
class ProcessedEventsTest extends IntegrationTest {

  @Autowired ProcessedEvents processedEvents;
  @Autowired JdbcTemplate jdbc;

  @Test
  void aRepeatIsSkipped() {
    UUID eventId = Ids.newId();
    byte[] message = TestMessages.event(eventId, null);

    assertThat(processedEvents.handleOnce("test.consumer", message, () -> record(eventId)))
        .isTrue();
    assertThat(processedEvents.handleOnce("test.consumer", message, () -> record(eventId)))
        .isFalse();
    assertThat(handled(eventId)).isEqualTo(1);
  }

  @Test
  void eachConsumerHandlesItOnce() {
    UUID eventId = Ids.newId();
    byte[] message = TestMessages.event(eventId, null);
    assertThat(processedEvents.handleOnce("test.first", message, () -> {})).isTrue();
    assertThat(processedEvents.handleOnce("test.second", message, () -> {})).isTrue();
  }

  @Test
  void theHandlerRunsAsTheEventsTenant() {
    UUID eventId = Ids.newId();
    UUID tenant = Ids.newId();
    processedEvents.handleOnce(
        "test.consumer", TestMessages.event(eventId, tenant), () -> record(eventId));
    String seen =
        jdbc.queryForObject(
            "select tenant_seen from handled where event_id = ?", String.class, eventId);
    assertThat(seen).isEqualTo(tenant.toString());
  }

  @Test
  void aFailedHandlerCanBeRetried() {
    UUID eventId = Ids.newId();
    byte[] message = TestMessages.event(eventId, null);
    assertThatThrownBy(() ->
            processedEvents.handleOnce(
                "test.consumer",
                message,
                () -> {
                  record(eventId);
                  throw new IllegalStateException("handler failed");
                }))
        .isInstanceOf(IllegalStateException.class);
    assertThat(handled(eventId)).isZero();

    assertThat(processedEvents.handleOnce("test.consumer", message, () -> record(eventId)))
        .isTrue();
    assertThat(handled(eventId)).isEqualTo(1);
  }

  @Test
  void theLibrarysTablesHaveTheirOwnHistory() {
    Integer service =
        jdbc.queryForObject(
            "select count(*) from flyway_schema_history where success", Integer.class);
    Integer platform =
        jdbc.queryForObject(
            "select count(*) from platform_schema_history where version = '1' and success",
            Integer.class);
    assertThat(service).isPositive();
    assertThat(platform).isEqualTo(1);
  }

  private void record(UUID eventId) {
    jdbc.update(
        "insert into handled (event_id, tenant_seen) values (?, current_setting('app.tenant_id', true))",
        eventId);
  }

  private Integer handled(UUID eventId) {
    return jdbc.queryForObject(
        "select count(*) from handled where event_id = ?", Integer.class, eventId);
  }
}

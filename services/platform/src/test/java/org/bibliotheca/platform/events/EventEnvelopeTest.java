package org.bibliotheca.platform.events;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.google.protobuf.ByteString;
import com.google.protobuf.CodedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Reads the envelope exactly as protobuf-java writes it. */
class EventEnvelopeTest {

  private static final String EVENT = "0194f5c2-7b1a-7c3d-8e4f-5a6b7c8d9e0f";
  private static final String TENANT = "0194f5c2-7b1a-7000-8000-000000000001";

  @Test
  void readsEveryField() throws IOException {
    EventEnvelope envelope = EventEnvelope.read(message(envelope(EVENT, TENANT), true));
    assertThat(envelope.eventId()).isEqualTo(UUID.fromString(EVENT));
    assertThat(envelope.occurredAt()).isEqualTo("2026-12-26T09:30:00.000Z");
    assertThat(envelope.producer()).isEqualTo("borrow");
    assertThat(envelope.tenantId()).contains(UUID.fromString(TENANT));
    assertThat(envelope.traceparent()).startsWith("00-");
  }

  @Test
  void findsTheEnvelopeAfterOtherFields() throws IOException {
    EventEnvelope envelope = EventEnvelope.read(message(envelope(EVENT, null), false));
    assertThat(envelope.eventId()).isEqualTo(UUID.fromString(EVENT));
    assertThat(envelope.tenantId()).isEmpty();
  }

  @Test
  void skipsFieldsAddedToTheEnvelopeLater() throws IOException {
    byte[] envelope =
        write(out -> {
          out.writeString(1, EVENT);
          out.writeInt64(9, 42);
          out.writeFixed32(10, 7);
          out.writeFixed64(11, 7);
          out.writeString(12, "a future field");
        });
    assertThat(EventEnvelope.read(message(envelope, true)).eventId())
        .isEqualTo(UUID.fromString(EVENT));
  }

  @Test
  void refusesMessagesWithoutAUsableEnvelope() throws IOException {
    byte[] noEnvelope = write(out -> out.writeString(2, "account"));
    byte[] noEventId = message(write(out -> out.writeString(3, "borrow")), true);
    byte[] badEventId = message(envelope("not-a-uuid", null), true);
    byte[] badTenant = message(envelope(EVENT, "library-1"), true);
    byte[] full = message(envelope(EVENT, TENANT), true);
    byte[] truncated = java.util.Arrays.copyOf(full, full.length / 2);

    for (byte[] bad : new byte[][] {noEnvelope, noEventId, badEventId, badTenant, truncated, {}}) {
      assertThatThrownBy(() -> EventEnvelope.read(bad))
          .isInstanceOf(IllegalArgumentException.class);
    }
  }

  @Test
  void newEnvelopesMatchTheirTime() {
    Instant now = Instant.parse("2026-12-26T09:30:00.123456Z");
    EventEnvelopes envelopes = new EventEnvelopes("borrow", Clock.fixed(now, ZoneOffset.UTC));
    NewEnvelope envelope = envelopes.next(UUID.fromString(TENANT));
    UUID id = UUID.fromString(envelope.eventId());
    assertThat(id.version()).isEqualTo(7);
    assertThat(id.getMostSignificantBits() >>> 16).isEqualTo(now.toEpochMilli());
    assertThat(envelope.occurredAt()).isEqualTo("2026-12-26T09:30:00.123Z");
    assertThat(envelope.producer()).isEqualTo("borrow");
    assertThat(envelope.tenantId()).contains(TENANT);
    assertThat(envelopes.next().tenantId()).isEmpty();
  }

  private static byte[] envelope(String eventId, String tenant) throws IOException {
    return write(out -> {
      out.writeString(1, eventId);
      out.writeString(2, "2026-12-26T09:30:00.000Z");
      out.writeString(3, "borrow");
      if (tenant != null) {
        out.writeString(4, tenant);
      }
      out.writeString(5, "00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01");
    });
  }

  private static byte[] message(byte[] envelope, boolean envelopeFirst) throws IOException {
    return write(out -> {
      if (!envelopeFirst) {
        out.writeString(2, "account");
        out.writeInt64(3, 5);
      }
      out.writeBytes(1, ByteString.copyFrom(envelope));
      if (envelopeFirst) {
        out.writeString(2, "account");
      }
    });
  }

  interface Writer {
    void write(CodedOutputStream out) throws IOException;
  }

  private static byte[] write(Writer writer) throws IOException {
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    CodedOutputStream out = CodedOutputStream.newInstance(bytes);
    writer.write(out);
    out.flush();
    return bytes.toByteArray();
  }
}

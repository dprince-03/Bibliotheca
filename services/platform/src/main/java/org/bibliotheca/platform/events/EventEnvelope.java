package org.bibliotheca.platform.events;

import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.UUID;

/**
 * The envelope of an event or job, read from its Protobuf bytes (docs/EVENTS_AND_JOBS.md). Every
 * message in {@code contracts/proto} carries {@code bibliotheca.common.v1.Envelope} as field 1, so
 * this reads it from any message without generated code.
 */
public final class EventEnvelope {

  private final UUID eventId;
  private final String occurredAt;
  private final String producer;
  private final UUID tenantId;
  private final String traceparent;

  private EventEnvelope(
      UUID eventId, String occurredAt, String producer, UUID tenantId, String traceparent) {
    this.eventId = eventId;
    this.occurredAt = occurredAt;
    this.producer = producer;
    this.tenantId = tenantId;
    this.traceparent = traceparent;
  }

  /**
   * @throws IllegalArgumentException if the message has no envelope or no valid event ID
   */
  public static EventEnvelope read(byte[] message) {
    WireReader outer = new WireReader(message, 0, message.length);
    while (outer.hasMore()) {
      int tag = outer.readVarint32();
      if (tag == ((1 << 3) | WireReader.LENGTH_DELIMITED)) {
        int length = outer.readVarint32();
        return readEnvelope(new WireReader(message, outer.position(), length));
      }
      outer.skip(tag & 7);
    }
    throw new IllegalArgumentException("message has no envelope in field 1");
  }

  private static EventEnvelope readEnvelope(WireReader in) {
    String eventId = null;
    String occurredAt = "";
    String producer = "";
    String tenantId = null;
    String traceparent = "";
    while (in.hasMore()) {
      int tag = in.readVarint32();
      int field = tag >>> 3;
      if ((tag & 7) != WireReader.LENGTH_DELIMITED || field < 1 || field > 5) {
        in.skip(tag & 7);
        continue;
      }
      String value = in.readString();
      switch (field) {
        case 1 -> eventId = value;
        case 2 -> occurredAt = value;
        case 3 -> producer = value;
        case 4 -> tenantId = value;
        default -> traceparent = value;
      }
    }
    if (eventId == null || eventId.isEmpty()) {
      throw new IllegalArgumentException("envelope has no event_id");
    }
    return new EventEnvelope(
        uuid(eventId, "event_id"),
        occurredAt,
        producer,
        tenantId == null || tenantId.isEmpty() ? null : uuid(tenantId, "tenant_id"),
        traceparent);
  }

  private static UUID uuid(String value, String field) {
    try {
      return UUID.fromString(value);
    } catch (IllegalArgumentException e) {
      throw new IllegalArgumentException("envelope " + field + " is not a UUID", e);
    }
  }

  public UUID eventId() {
    return eventId;
  }

  public String occurredAt() {
    return occurredAt;
  }

  public String producer() {
    return producer;
  }

  public Optional<UUID> tenantId() {
    return Optional.ofNullable(tenantId);
  }

  public String traceparent() {
    return traceparent;
  }

  /** Just enough of the Protobuf wire format to find and read the envelope. */
  private static final class WireReader {
    static final int VARINT = 0;
    static final int FIXED64 = 1;
    static final int LENGTH_DELIMITED = 2;
    static final int FIXED32 = 5;

    private final byte[] bytes;
    private final int end;
    private int position;

    WireReader(byte[] bytes, int offset, int length) {
      if (offset < 0 || length < 0 || offset + length > bytes.length) {
        throw new IllegalArgumentException("message is truncated");
      }
      this.bytes = bytes;
      this.position = offset;
      this.end = offset + length;
    }

    boolean hasMore() {
      return position < end;
    }

    int position() {
      return position;
    }

    int readVarint32() {
      long value = readVarint64();
      if (value < 0 || value > Integer.MAX_VALUE) {
        throw new IllegalArgumentException("message is malformed");
      }
      return (int) value;
    }

    long readVarint64() {
      long value = 0;
      for (int shift = 0; shift < 64; shift += 7) {
        byte b = next();
        value |= (long) (b & 0x7f) << shift;
        if ((b & 0x80) == 0) {
          return value;
        }
      }
      throw new IllegalArgumentException("message is malformed");
    }

    String readString() {
      int length = readVarint32();
      advance(length);
      return new String(bytes, position - length, length, StandardCharsets.UTF_8);
    }

    void skip(int wireType) {
      switch (wireType) {
        case VARINT -> readVarint64();
        case FIXED64 -> advance(8);
        case LENGTH_DELIMITED -> advance(readVarint32());
        case FIXED32 -> advance(4);
        default -> throw new IllegalArgumentException("message is malformed");
      }
    }

    private byte next() {
      if (position >= end) {
        throw new IllegalArgumentException("message is truncated");
      }
      return bytes[position++];
    }

    private void advance(int count) {
      if (count < 0 || count > end - position) {
        throw new IllegalArgumentException("message is truncated");
      }
      position += count;
    }
  }
}

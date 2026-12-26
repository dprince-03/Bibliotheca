package org.bibliotheca.platform;

import com.google.protobuf.ByteString;
import com.google.protobuf.CodedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.UUID;

/**
 * Protobuf bytes shaped like a generated event, such as auth's AccountRegistered: the envelope in
 * field 1, the event's own fields after it. Written with protobuf-java's encoder.
 */
final class TestMessages {

  private TestMessages() {}

  static byte[] event(UUID eventId, UUID tenantIdOrNull) {
    return event(
        envelope(eventId.toString(), tenantIdOrNull == null ? null : tenantIdOrNull.toString()));
  }

  static byte[] event(byte[] envelope) {
    return write(out -> {
      out.writeBytes(1, ByteString.copyFrom(envelope));
      out.writeString(2, UUID.randomUUID().toString()); // account_id
    });
  }

  static byte[] envelope(String eventId, String tenantIdOrNull) {
    return write(out -> {
      out.writeString(1, eventId);
      out.writeString(2, "2026-12-26T09:30:00.000Z");
      out.writeString(3, "platform-test");
      if (tenantIdOrNull != null) {
        out.writeString(4, tenantIdOrNull);
      }
      out.writeString(5, "00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01");
    });
  }

  interface Writer {
    void write(CodedOutputStream out) throws IOException;
  }

  static byte[] write(Writer writer) {
    try {
      ByteArrayOutputStream bytes = new ByteArrayOutputStream();
      CodedOutputStream out = CodedOutputStream.newInstance(bytes);
      writer.write(out);
      out.flush();
      return bytes.toByteArray();
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }
}

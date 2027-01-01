package org.bibliotheca.files.application;

import java.net.URI;
import java.time.Duration;
import java.util.Map;
import java.util.OptionalLong;

/** Object storage. Calls take time, so never make them inside a database transaction. */
public interface Storage {

  enum Area {
    /** What nobody has checked. */
    QUARANTINE,
    DOCUMENTS
  }

  /**
   * A link that is enough on its own.
   *
   * @param headers what the client must send with it
   */
  record Link(URI url, Map<String, String> headers) {

    /** Whoever has the link has the file. */
    @Override
    public String toString() {
      return "Link[redacted]";
    }
  }

  /** Storage did not do it. Nothing is known about whether it did in part. */
  final class Unavailable extends RuntimeException {
    public Unavailable(Throwable cause) {
      super(cause);
    }
  }

  /** To send exactly this type and size to quarantine, once or more, until it ends. */
  Link uploadLink(String key, String contentType, long bytes, Duration lasts);

  /** To download under this name, never to open in the browser's page. */
  Link downloadLink(Area area, String key, String contentType, String fileName, Duration lasts);

  /** How big it is, or empty if it is not there. */
  OptionalLong size(Area area, String key);

  void copy(Area from, String fromKey, Area to, String toKey);

  /** Deleting what is not there is fine. */
  void delete(Area area, String key);
}

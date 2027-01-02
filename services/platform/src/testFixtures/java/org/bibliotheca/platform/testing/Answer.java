package org.bibliotheca.platform.testing;

import java.net.http.HttpResponse;
import tools.jackson.databind.JsonNode;

/** What the service answered, with its body read as JSON when it is. */
public record Answer(int status, JsonNode body, HttpResponse<String> raw) {

  /** A field's text, or null. */
  public String text(String field) {
    return body.path(field).asString(null);
  }

  public String code() {
    return text("code");
  }

  public String etag() {
    return raw.headers().firstValue("ETag").orElseThrow();
  }

  /** For a step a test builds on: fails with what went wrong. */
  public Answer expect(int wanted) {
    if (status != wanted) {
      throw new AssertionError("expected " + wanted + ", was " + status + ": " + raw.body());
    }
    return this;
  }
}

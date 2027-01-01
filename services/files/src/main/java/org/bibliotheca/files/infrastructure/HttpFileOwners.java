package org.bibliotheca.files.infrastructure;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.bibliotheca.files.application.FileOwners;
import org.bibliotheca.platform.calls.ServiceCalls;
import org.bibliotheca.platform.calls.ServiceCalls.Reply;
import tools.jackson.databind.JsonNode;

/** Asks the owning service at /v1/internal/file-access-checks. */
public final class HttpFileOwners implements FileOwners {

  private final ServiceCalls calls;
  private final Map<String, URI> owners;

  public HttpFileOwners(ServiceCalls calls, Map<String, URI> owners) {
    this.calls = calls;
    this.owners = Map.copyOf(owners);
  }

  @Override
  public boolean allows(String owner, UUID fileId, Asker asker) {
    URI address = owners.get(owner);
    if (address == null) {
      throw new NoAnswer("no address is set");
    }
    Map<String, Object> question = new LinkedHashMap<>();
    question.put("file_id", fileId.toString());
    question.put("account_id", asker.accountId().toString());
    if (asker.tenantIdOrNull() != null) {
      question.put("tenant_id", asker.tenantIdOrNull().toString());
    }
    question.put("roles", asker.roles().stream().sorted().toList());
    try {
      Reply reply =
          calls.call(owner, "POST", address.resolve("/v1/internal/file-access-checks"), question);
      if (reply.status() != 200) {
        throw new NoAnswer("status was " + reply.status());
      }
      JsonNode allowed = reply.json().path("allowed");
      if (!allowed.isBoolean()) {
        throw new NoAnswer("its answer was not understood");
      }
      return allowed.asBoolean();
    } catch (ServiceCalls.NoAnswer e) {
      throw new NoAnswer(e.getMessage());
    }
  }
}

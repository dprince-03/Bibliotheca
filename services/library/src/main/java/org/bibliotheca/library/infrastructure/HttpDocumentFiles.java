package org.bibliotheca.library.infrastructure;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.bibliotheca.library.application.DocumentFiles;
import org.bibliotheca.platform.calls.ServiceCalls;
import org.bibliotheca.platform.calls.ServiceCalls.NoAnswer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class HttpDocumentFiles implements DocumentFiles {

  private static final Logger log = LoggerFactory.getLogger(HttpDocumentFiles.class);

  private final ServiceCalls calls;
  private final URI files;

  public HttpDocumentFiles(ServiceCalls calls, URI files) {
    this.calls = calls;
    this.files = files.resolve("/v1/internal/files/");
  }

  @Override
  public Map<UUID, Claim> claim(UUID uploader, List<UUID> ids) {
    Map<UUID, Claim> answers = new LinkedHashMap<>();
    // The first on its own, so the others find a token already there.
    answers.put(ids.getFirst(), claim(uploader, ids.getFirst()));
    if (answers.containsValue(Claim.NO_ANSWER)) {
      return answers; // the others would only wait as long
    }
    Map<UUID, CompletableFuture<Claim>> waiting = new LinkedHashMap<>();
    for (UUID id : ids.subList(1, ids.size())) {
      CompletableFuture<Claim> answer = new CompletableFuture<>();
      Thread.ofVirtual().start(() -> answer.complete(claim(uploader, id)));
      waiting.put(id, answer);
    }
    waiting.forEach((id, answer) -> answers.put(id, answer.join()));
    return answers;
  }

  @Override
  public boolean release(UUID uploader, UUID file) {
    // Claiming proves who uploaded it. A claimed file is kept until it is deleted here; one that
    // cannot be claimed is not ours to delete, and files removes it itself when nobody uses it.
    return switch (claim(uploader, file)) {
      case UNKNOWN, NOT_READY -> true;
      case NO_ANSWER -> false;
      case CLAIMED -> {
        try {
          yield calls.call("files", "DELETE", files.resolve(file.toString()), null).status() == 204;
        } catch (NoAnswer e) {
          yield false;
        }
      }
    };
  }

  private Claim claim(UUID uploader, UUID file) {
    try {
      int status =
          calls
              .call(
                  "files",
                  "PUT",
                  files.resolve(file + "/claim"),
                  Map.of("account_id", uploader.toString()))
              .status();
      return switch (status) {
        case 200 -> Claim.CLAIMED;
        case 404 -> Claim.UNKNOWN;
        case 409 -> Claim.NOT_READY;
        default -> throw new NoAnswer("status was " + status);
      };
    } catch (RuntimeException e) { // never thrown away on a virtual thread, where nobody looks
      log.warn(
          "files did not answer: {}",
          e instanceof NoAnswer ? e.getMessage() : e.getClass().getSimpleName());
      return Claim.NO_ANSWER;
    }
  }
}

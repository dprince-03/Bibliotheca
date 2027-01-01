package org.bibliotheca.library.api;

import static org.bibliotheca.library.api.Http.REVIEW_ROLE;

import java.util.List;
import java.util.UUID;
import org.bibliotheca.library.application.Documents;
import org.bibliotheca.platform.problem.ProblemException;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** For files only, with a service token. files has checked the person's own token. */
@RestController
class FileAccessController {

  record Question(UUID fileId, UUID accountId, UUID tenantId, List<String> roles) {}

  record AccessAnswer(boolean allowed) {}

  private final Documents documents;

  FileAccessController(Documents documents) {
    this.documents = documents;
  }

  @PostMapping("/v1/internal/file-access-checks")
  AccessAnswer check(@RequestBody Question question) {
    if (question.fileId() == null || question.accountId() == null || question.roles() == null) {
      throw new ProblemException(
          400, "VALIDATION_FAILED", "Invalid request", "file_id, account_id and roles are needed.");
    }
    return new AccessAnswer(
        documents.mayRead(
            question.fileId(), question.accountId(), question.roles().contains(REVIEW_ROLE)));
  }
}

package org.bibliotheca.files.infrastructure;

import bibliotheca.files.v1.Events.FileBlocked;
import bibliotheca.files.v1.Events.FileReady;
import org.bibliotheca.files.application.FileEvents;
import org.bibliotheca.files.application.StoredFile;
import org.bibliotheca.platform.outbox.Outbox;
import org.springframework.stereotype.Component;

@Component
class OutboxFileEvents implements FileEvents {

  static final String READY = "files.file.ready.v1";
  static final String BLOCKED = "files.file.blocked.v1";

  private final Outbox outbox;
  private final Envelopes envelopes;

  OutboxFileEvents(Outbox outbox, Envelopes envelopes) {
    this.outbox = outbox;
    this.envelopes = envelopes;
  }

  @Override
  public void ready(StoredFile file) {
    outbox.add(
        READY,
        file.id().toString(),
        FileReady.newBuilder()
            .setEnvelope(envelopes.next(file.tenantId()))
            .setFileId(file.id().toString())
            .setOwnerService(file.purpose().owner())
            .build()
            .toByteArray());
  }

  @Override
  public void blocked(StoredFile file, String reasonCode) {
    outbox.add(
        BLOCKED,
        file.id().toString(),
        FileBlocked.newBuilder()
            .setEnvelope(envelopes.next(file.tenantId()))
            .setFileId(file.id().toString())
            .setOwnerService(file.purpose().owner())
            .setReasonCode(reasonCode)
            .build()
            .toByteArray());
  }
}

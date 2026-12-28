package org.bibliotheca.audit.domain;

import java.util.List;

/** Where records are kept. Records are never changed or removed before 7 years. */
public interface AuditRecords {

  /** Keeps the record; a second record with the same ID is ignored. */
  void add(AuditRecord record);

  /** Up to {@code query.limit() + 1} records, so the caller can tell if there is another page. */
  List<AuditRecord> find(AuditQuery query);
}

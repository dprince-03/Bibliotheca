package org.bibliotheca.audit.application;

import java.util.List;
import org.bibliotheca.audit.domain.AuditQuery;
import org.bibliotheca.audit.domain.AuditRecord;
import org.bibliotheca.audit.domain.AuditRecords;
import org.bibliotheca.audit.domain.AuditRules;
import org.springframework.stereotype.Service;

/** Keeping and reading audit records. */
@Service
public class AuditLog {

  private final AuditRecords records;

  public AuditLog(AuditRecords records) {
    this.records = records;
  }

  /**
   * Keeps a record. A record already kept, by event ID, is ignored.
   *
   * @throws org.bibliotheca.audit.domain.InvalidAuditRecord if it breaks a rule
   */
  public void record(AuditRecord record) {
    AuditRules.check(record);
    records.add(record);
  }

  /** One page, newest first, and where the next page starts if there is one. */
  public Page list(AuditQuery query) {
    List<AuditRecord> found = records.find(query);
    if (found.size() <= query.limit()) {
      return new Page(found, null);
    }
    List<AuditRecord> page = found.subList(0, query.limit());
    AuditRecord last = page.getLast();
    return new Page(page, new AuditQuery.Position(last.occurredAt(), last.id()));
  }

  /**
   * @param next null on the last page
   */
  public record Page(List<AuditRecord> items, AuditQuery.Position next) {}
}

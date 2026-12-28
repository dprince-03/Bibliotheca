package org.bibliotheca.audit.infrastructure;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.bibliotheca.audit.domain.ActorType;
import org.bibliotheca.audit.domain.AuditQuery;
import org.bibliotheca.audit.domain.AuditRecord;
import org.bibliotheca.audit.domain.AuditRecords;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Audit records in PostgreSQL (V1__baseline.sql). */
@Repository
class JdbcAuditRecords implements AuditRecords {

  private static final String COLUMNS =
      "id, occurred_at, producer, action, actor_type, actor_account_id, tenant_id, target_type,"
          + " target_id, reason_code, trace_id";

  private final JdbcClient jdbc;

  JdbcAuditRecords(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public void add(AuditRecord r) {
    jdbc.sql(
            "insert into audit_records ("
                + COLUMNS
                + ") values (:id, :occurredAt, :producer, :action, :actorType, :actorAccountId,"
                + " :tenantId, :targetType, :targetId, :reasonCode, :traceId)"
                + " on conflict (id) do nothing")
        .param("id", r.id())
        .param("occurredAt", Timestamp.from(r.occurredAt()))
        .param("producer", r.producer())
        .param("action", r.action())
        .param("actorType", r.actorType().name().toLowerCase())
        .param("actorAccountId", r.actorAccountId())
        .param("tenantId", r.tenantId())
        .param("targetType", r.targetType())
        .param("targetId", r.targetId())
        .param("reasonCode", r.reasonCode())
        .param("traceId", r.traceId())
        .update();
  }

  @Override
  public List<AuditRecord> find(AuditQuery q) {
    List<String> where = new ArrayList<>();
    var sql = new StringBuilder("select " + COLUMNS + ", recorded_at from audit_records");
    var params = new java.util.HashMap<String, Object>();
    filter(where, params, "tenant_id = :tenantId", "tenantId", q.tenantId());
    filter(where, params, "actor_account_id = :actor", "actor", q.actorAccountId());
    filter(where, params, "action = :action", "action", q.action());
    filter(where, params, "target_type = :targetType", "targetType", q.targetType());
    filter(where, params, "target_id = :targetId", "targetId", q.targetId());
    filter(where, params, "occurred_at >= :from", "from", ts(q.from()));
    filter(where, params, "occurred_at < :to", "to", ts(q.to()));
    if (q.after() != null) {
      where.add("(occurred_at, id) < (:afterAt, :afterId)");
      params.put("afterAt", ts(q.after().occurredAt()));
      params.put("afterId", q.after().id());
    }
    if (!where.isEmpty()) {
      sql.append(" where ").append(String.join(" and ", where));
    }
    sql.append(" order by occurred_at desc, id desc limit :limit");
    params.put("limit", q.limit() + 1);
    return jdbc.sql(sql.toString()).params(params).query(JdbcAuditRecords::row).list();
  }

  private static void filter(
      List<String> where,
      java.util.Map<String, Object> params,
      String clause,
      String name,
      Object value) {
    if (value != null) {
      where.add(clause);
      params.put(name, value);
    }
  }

  private static Timestamp ts(java.time.Instant instant) {
    return instant == null ? null : Timestamp.from(instant);
  }

  private static AuditRecord row(ResultSet rs, int n) throws SQLException {
    return new AuditRecord(
        rs.getObject("id", UUID.class),
        rs.getTimestamp("occurred_at").toInstant(),
        rs.getString("producer"),
        rs.getString("action"),
        ActorType.valueOf(rs.getString("actor_type").toUpperCase()),
        rs.getObject("actor_account_id", UUID.class),
        rs.getObject("tenant_id", UUID.class),
        rs.getString("target_type"),
        rs.getString("target_id"),
        rs.getString("reason_code"),
        rs.getString("trace_id"),
        rs.getTimestamp("recorded_at").toInstant());
  }
}

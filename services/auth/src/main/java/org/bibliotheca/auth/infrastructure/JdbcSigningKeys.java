package org.bibliotheca.auth.infrastructure;

import com.nimbusds.jose.jwk.RSAKey;
import java.nio.charset.StandardCharsets;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.text.ParseException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.bibliotheca.auth.application.SigningKeyStore;
import org.bibliotheca.auth.domain.KeySchedule;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** Signing keys in PostgreSQL; the private key is sealed with the master key. */
@Repository
class JdbcSigningKeys implements SigningKeyStore {

  /** Any constant unique within auth: replicas wait on it while one rotates. */
  private static final long ROTATION_LOCK = 0x617574685f6b6579L; // "auth_key"

  private final JdbcTemplate jdbc;
  private final SecretBox box;

  JdbcSigningKeys(JdbcTemplate jdbc, SecretBox box) {
    this.jdbc = jdbc;
    this.box = box;
  }

  @Override
  public void lockForRotation() {
    jdbc.queryForObject("select pg_advisory_xact_lock(?)::text", String.class, ROTATION_LOCK);
  }

  @Override
  public List<KeySchedule> schedules() {
    return jdbc.query(
        "select kid, publish_from, sign_from, sign_until, publish_until from signing_keys",
        (rs, n) -> schedule(rs));
  }

  @Override
  public List<StoredKey> load() {
    return jdbc.query(
        "select kid, publish_from, sign_from, sign_until, publish_until, private_jwk_sealed"
            + " from signing_keys",
        (rs, n) -> {
          KeySchedule schedule = schedule(rs);
          byte[] json = box.open(rs.getBytes("private_jwk_sealed"), context(schedule.kid()));
          try {
            return new StoredKey(schedule, RSAKey.parse(new String(json, StandardCharsets.UTF_8)));
          } catch (ParseException e) {
            throw new IllegalStateException("a stored signing key is not a JWK");
          }
        });
  }

  @Override
  public void add(KeySchedule schedule, RSAKey key) {
    byte[] sealed =
        box.seal(key.toJSONString().getBytes(StandardCharsets.UTF_8), context(schedule.kid()));
    jdbc.update(
        "insert into signing_keys (kid, algorithm, public_jwk, private_jwk_sealed, publish_from,"
            + " sign_from, sign_until, publish_until) values (?, 'RS256', ?::jsonb, ?, ?, ?, ?, ?)",
        schedule.kid(),
        key.toPublicJWK().toJSONString(),
        sealed,
        Timestamp.from(schedule.publishFrom()),
        Timestamp.from(schedule.signFrom()),
        Timestamp.from(schedule.signUntil()),
        Timestamp.from(schedule.publishUntil()));
  }

  @Override
  public void delete(UUID kid) {
    jdbc.update("delete from signing_keys where kid = ?", kid);
  }

  private static String context(UUID kid) {
    return "signing_keys:" + kid;
  }

  private static KeySchedule schedule(ResultSet rs) throws SQLException {
    return new KeySchedule(
        rs.getObject("kid", UUID.class),
        instant(rs, "publish_from"),
        instant(rs, "sign_from"),
        instant(rs, "sign_until"),
        instant(rs, "publish_until"));
  }

  private static Instant instant(ResultSet rs, String column) throws SQLException {
    return rs.getTimestamp(column).toInstant();
  }
}

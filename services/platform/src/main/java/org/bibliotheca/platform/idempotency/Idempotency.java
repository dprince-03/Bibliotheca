package org.bibliotheca.platform.idempotency;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import org.bibliotheca.platform.rules.Refused;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Does a request once, however often it is sent (docs/API.md, "Idempotency"). The key is kept in
 * the same transaction as the work for 24 hours, with the ID of what the work made, so a repeat
 * answers with that and does nothing. Two at once: the second waits for the first.
 */
public final class Idempotency {

  private final JdbcTemplate jdbc;

  public Idempotency(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  /**
   * Call inside the transaction.
   *
   * @param operation a stable name, such as {@code loans.create}
   * @param request what was asked for, to notice a key used again for something else
   * @param work makes the thing and gives its ID; when it throws, the key is free again
   * @return the ID from this time or the first
   */
  public UUID once(
      UUID accountId, String operation, UUID key, Object request, Supplier<UUID> work) {
    if (!TransactionSynchronizationManager.isActualTransactionActive()) {
      throw new IllegalStateException("The key must be kept with the work, in one transaction");
    }
    byte[] hash = hash(String.valueOf(request));
    int first =
        jdbc.update(
            "insert into platform_idempotency_keys (account_id, operation, key, request_hash)"
                + " values (?, ?, ?, ?) on conflict do nothing",
            accountId,
            operation,
            key,
            hash);
    if (first == 1) {
      UUID made = work.get();
      jdbc.update(
          "update platform_idempotency_keys set result_id = ?"
              + " where account_id = ? and operation = ? and key = ?",
          made,
          accountId,
          operation,
          key);
      return made;
    }
    Map<String, Object> kept =
        jdbc.queryForMap(
            "select request_hash, result_id from platform_idempotency_keys"
                + " where account_id = ? and operation = ? and key = ?",
            accountId,
            operation,
            key);
    if (!MessageDigest.isEqual(hash, (byte[]) kept.get("request_hash"))) {
      throw Refused.rule(
          "IDEMPOTENCY_KEY_REUSED", "This Idempotency-Key was used for a different request.");
    }
    return (UUID) kept.get("result_id");
  }

  private static byte[] hash(String request) {
    try {
      return MessageDigest.getInstance("SHA-256").digest(request.getBytes(StandardCharsets.UTF_8));
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException(e);
    }
  }
}

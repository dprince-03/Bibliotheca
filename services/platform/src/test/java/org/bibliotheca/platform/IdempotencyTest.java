package org.bibliotheca.platform;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;
import org.bibliotheca.platform.idempotency.Idempotency;
import org.bibliotheca.platform.ids.Ids;
import org.bibliotheca.platform.rules.Refused;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionTemplate;

class IdempotencyTest extends IntegrationTest {

  @Autowired Idempotency idempotency;
  @Autowired TransactionTemplate transactions;

  private final UUID account = Ids.newId();
  private final UUID key = UUID.randomUUID();
  private final AtomicInteger done = new AtomicInteger();

  private UUID send(UUID who, Object request) {
    return transactions.execute(status ->
        idempotency.once(
            who,
            "test.make",
            key,
            request,
            () -> {
              done.incrementAndGet();
              return Ids.newId();
            }));
  }

  @Test
  void aRepeatGetsWhatTheFirstMade() {
    UUID first = send(account, "a");
    assertThat(send(account, "a")).isEqualTo(first);
    assertThat(send(Ids.newId(), "a")).as("another person's key").isNotEqualTo(first);
    assertThat(done).hasValue(2);
  }

  @Test
  void aKeyIsForOneRequest() {
    send(account, "a");
    assertThatThrownBy(() -> send(account, "b"))
        .isInstanceOfSatisfying(
            Refused.class, e -> assertThat(e.code()).isEqualTo("IDEMPOTENCY_KEY_REUSED"));
  }

  @Test
  void manyAtOnceDoItOnce() {
    List<UUID> made =
        IntStream.range(0, 8)
            .mapToObj(i -> CompletableFuture.supplyAsync(() -> send(account, "a")))
            .toList()
            .stream()
            .map(CompletableFuture::join)
            .toList();
    assertThat(made).containsOnly(made.getFirst());
    assertThat(done).hasValue(1);
  }

  @Test
  void aFailureFreesTheKey() {
    assertThatThrownBy(() ->
            transactions.execute(status ->
                idempotency.once(
                    account,
                    "test.make",
                    key,
                    "a",
                    () -> {
                      throw new IllegalStateException();
                    })))
        .isInstanceOf(IllegalStateException.class);
    send(account, "a");
    assertThat(done).hasValue(1);
  }

  @Test
  void needsATransaction() {
    assertThatThrownBy(() -> idempotency.once(account, "x", key, "a", Ids::newId))
        .isInstanceOf(IllegalStateException.class);
  }
}

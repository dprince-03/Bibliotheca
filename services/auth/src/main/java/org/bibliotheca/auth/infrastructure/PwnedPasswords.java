package org.bibliotheca.auth.infrastructure;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.Locale;
import org.bibliotheca.auth.application.BreachedPasswords;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Have I Been Pwned's range API (k-anonymity): only the first 5 characters of the password's SHA-1
 * are sent, and the matching suffixes come back to be compared here. The password, and its full
 * hash, never leave auth. Padding makes every answer about the same size, so the answer's length
 * says nothing either.
 */
public final class PwnedPasswords implements BreachedPasswords {

  private static final Logger log = LoggerFactory.getLogger(PwnedPasswords.class);

  private final HttpClient http;
  private final URI rangeUrl;
  private final Duration timeout;
  private final Counter skipped;

  /**
   * @param rangeUrl such as {@code https://api.pwnedpasswords.com/range/}
   */
  public PwnedPasswords(HttpClient http, URI rangeUrl, Duration timeout, MeterRegistry meters) {
    this.http = http;
    this.rangeUrl = rangeUrl;
    this.timeout = timeout;
    this.skipped =
        Counter.builder("auth.breached_password_check.skipped")
            .description("Passwords accepted without the breach check, because it failed")
            .register(meters);
  }

  @Override
  public Result check(String password) {
    String sha1 = sha1(password);
    String prefix = sha1.substring(0, 5);
    String suffix = sha1.substring(5);
    try {
      HttpResponse<String> response =
          http.send(
              HttpRequest.newBuilder(rangeUrl.resolve(prefix))
                  .timeout(timeout)
                  .header("Add-Padding", "true")
                  .header("User-Agent", "bibliotheca-auth")
                  .build(),
              HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
      if (response.statusCode() != 200) {
        return unknown("status " + response.statusCode());
      }
      for (String line : response.body().split("\r?\n")) {
        int colon = line.indexOf(':');
        // Padding lines have a count of 0: they are not breaches.
        if (colon == suffix.length()
            && line.regionMatches(true, 0, suffix, 0, suffix.length())
            && !line.substring(colon + 1).strip().equals("0")) {
          return Result.BREACHED;
        }
      }
      return Result.NOT_FOUND;
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      return unknown("interrupted");
    } catch (Exception e) {
      return unknown(e.getClass().getSimpleName());
    }
  }

  private Result unknown(String why) {
    skipped.increment();
    log.warn("breached-password check skipped: {}", why); // no password, no hash
    return Result.UNKNOWN;
  }

  private static String sha1(String password) {
    try {
      byte[] digest =
          MessageDigest.getInstance("SHA-1").digest(password.getBytes(StandardCharsets.UTF_8));
      return HexFormat.of().formatHex(digest).toUpperCase(Locale.ROOT);
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException("every JVM has SHA-1", e);
    }
  }
}

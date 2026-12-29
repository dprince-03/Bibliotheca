package org.bibliotheca.auth.api;

import java.time.Duration;
import java.util.Map;
import org.bibliotheca.auth.application.SigningKeys;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** The public keys that check access tokens. Public: the gateway and every service fetch it. */
@RestController
class JwksController {

  private final SigningKeys keys;

  JwksController(SigningKeys keys) {
    this.keys = keys;
  }

  /**
   * Five minutes of caching: a new key is published a day before it signs, and an old one stays a
   * day after, so caches never miss a key in normal rotation.
   */
  @GetMapping("/v1/jwks")
  ResponseEntity<Map<String, Object>> jwks() {
    return ResponseEntity.ok()
        .cacheControl(CacheControl.maxAge(Duration.ofMinutes(5)).cachePublic())
        .body(keys.published().toJSONObject(true));
  }
}

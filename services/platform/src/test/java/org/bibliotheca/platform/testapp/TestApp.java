package org.bibliotheca.platform.testapp;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bibliotheca.platform.caller.Caller;
import org.bibliotheca.platform.caller.CallerContext;
import org.bibliotheca.platform.problem.ProblemException;
import org.bibliotheca.platform.rules.Refused;
import org.bibliotheca.platform.security.Person;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** A small service that uses the library the way real services will. */
@SpringBootApplication
public class TestApp {

  @RestController
  static class Endpoints {

    @GetMapping("/v1/whoami")
    Map<String, String> whoami() {
      Caller caller = CallerContext.current().orElseThrow();
      Map<String, String> body = new LinkedHashMap<>();
      body.put("account", caller.accountId().map(UUID::toString).orElse(""));
      body.put("tenant", caller.tenantId().map(UUID::toString).orElse(""));
      return body;
    }

    @GetMapping("/v1/loan-limit")
    void loanLimit(@RequestParam(name = "member", required = false) String member) {
      throw new ProblemException(
          422,
          "LOAN_LIMIT_REACHED",
          "Loan limit reached",
          "This member already has 5 books on loan.");
    }

    @GetMapping("/v1/broken")
    void broken() {
      throw new IllegalStateException("duplicate key: email=someone@example.com");
    }

    @GetMapping("/v1/refused")
    void refused(@RequestParam(name = "kind") String kind) {
      throw new Refused(Refused.Kind.valueOf(kind), "BECAUSE", "Because.");
    }

    @GetMapping("/v1/desk")
    Map<String, String> desk(@AuthenticationPrincipal Jwt token) {
      return Map.of("tenant", Person.of(token).as(Set.of("librarian")).tenantId().toString());
    }

    @GetMapping("/public/mine")
    Map<String, String> mine(@AuthenticationPrincipal Jwt token) {
      return Map.of("account", Person.of(token).accountId().toString());
    }

    @PostMapping("/v1/shelves")
    Map<String, String> createShelf(@Valid @RequestBody Shelf shelf) {
      return Map.of("name", shelf.name());
    }

    @PostMapping("/v1/internal/work")
    Map<String, String> internalWork() {
      return Map.of("ok", "yes");
    }

    @GetMapping("/public/ping")
    Map<String, String> ping() {
      return Map.of("ok", "yes");
    }
  }

  record Shelf(@NotBlank String name) {}
}

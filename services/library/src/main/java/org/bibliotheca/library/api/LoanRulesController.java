package org.bibliotheca.library.api;

import org.bibliotheca.library.application.LendingRules;
import org.bibliotheca.library.application.LoanRulesStore.Versioned;
import org.bibliotheca.library.domain.InvalidValue;
import org.bibliotheca.library.domain.LoanRules;
import org.bibliotheca.library.domain.LoanRules.Money;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The loan rules of the organisation in the token (LIB-08). */
@RestController
@RequestMapping("/v1/loan-rules")
class LoanRulesController {

  record MoneyBody(Long amountMinor, String currency) {}

  record LoanRulesForm(
      Integer loanDays,
      Integer maxLoans,
      Integer maxRenewals,
      Integer collectDays,
      Boolean finesEnabled,
      MoneyBody finePerDay) {

    LoanRules rules() {
      if (finesEnabled == null) {
        throw new InvalidValue("FINE_INVALID", "Say whether fines are on.");
      }
      return new LoanRules(
          orNone(loanDays),
          orNone(maxLoans),
          orNone(maxRenewals),
          orNone(collectDays),
          finesEnabled,
          finePerDay == null
              ? null
              : new Money(
                  finePerDay.amountMinor() == null ? 0 : finePerDay.amountMinor(),
                  finePerDay.currency()));
    }

    /** A number left out is out of every range, so the rule for its field refuses it. */
    private static int orNone(Integer value) {
      return value == null ? -1 : value;
    }
  }

  record LoanRulesBody(
      int loanDays,
      int maxLoans,
      int maxRenewals,
      int collectDays,
      boolean finesEnabled,
      MoneyBody finePerDay,
      boolean isDefault) {

    static LoanRulesBody of(LoanRules r, boolean isDefault) {
      Money fine = r.finePerDay();
      return new LoanRulesBody(
          r.loanDays(),
          r.maxLoans(),
          r.maxRenewals(),
          r.collectDays(),
          r.finesEnabled(),
          fine == null ? null : new MoneyBody(fine.amountMinor(), fine.currency()),
          isDefault);
    }
  }

  private final LendingRules lending;

  LoanRulesController(LendingRules lending) {
    this.lending = lending;
  }

  @GetMapping
  ResponseEntity<LoanRulesBody> get(@AuthenticationPrincipal Jwt token) {
    return answer(lending.get(Http.staff(token)));
  }

  @PutMapping
  ResponseEntity<LoanRulesBody> replace(
      @AuthenticationPrincipal Jwt token,
      @RequestHeader(name = "If-Match", required = false) String ifMatch,
      @RequestBody LoanRulesForm body) {
    return answer(lending.replace(Http.staff(token), Http.ifMatch(ifMatch), body.rules()));
  }

  private static ResponseEntity<LoanRulesBody> answer(Versioned v) {
    LoanRules r = v.rules();
    return ResponseEntity.ok()
        .eTag(Http.etag(v.version()))
        .body(LoanRulesBody.of(r, v.version() == 0));
  }
}

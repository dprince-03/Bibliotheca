package org.bibliotheca.library.api;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import org.bibliotheca.library.application.PlanStore.Current;
import org.bibliotheca.library.application.Plans;
import org.bibliotheca.library.domain.Plan;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Platform plans (LIB-04), and the one the token's organisation is on. */
@RestController
@RequestMapping("/v1/plans")
class PlansController {

  record PlanBody(String plan, Integer maxActiveMembers, boolean needsPayment) {}

  record PlanList(List<PlanBody> items) {}

  record PlanChoice(String plan) {}

  record CurrentPlan(String plan, String status, Instant periodEndAt) {

    static CurrentPlan of(Current c) {
      return new CurrentPlan(c.plan().code(), c.status(), c.periodEndAt());
    }
  }

  private final Plans plans;

  PlansController(Plans plans) {
    this.plans = plans;
  }

  @GetMapping
  PlanList list() {
    return new PlanList(
        Arrays.stream(Plan.values())
            .map(p -> new PlanBody(p.code(), p.maxActiveMembers(), p.needsPayment()))
            .toList());
  }

  @GetMapping("/current")
  CurrentPlan current(@AuthenticationPrincipal Jwt token) {
    return CurrentPlan.of(plans.get(Http.staff(token)));
  }

  @PutMapping("/current")
  CurrentPlan choose(@AuthenticationPrincipal Jwt token, @RequestBody PlanChoice body) {
    return CurrentPlan.of(plans.choose(Http.staff(token), Plan.parse(body.plan())));
  }
}

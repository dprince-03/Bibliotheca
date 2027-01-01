package org.bibliotheca.library.api;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.bibliotheca.library.api.BranchBodies.BranchBody;
import org.bibliotheca.library.application.TenantStore.Nearby;
import org.bibliotheca.library.application.Tenants;
import org.bibliotheca.library.domain.GeoPoint;
import org.bibliotheca.library.domain.InvalidValue;
import org.bibliotheca.platform.problem.ProblemException;
import org.bibliotheca.platform.security.TokenClaims;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Library pages. Public: a token is not needed, and only GET exists here. */
@RestController
@RequestMapping("/v1/tenants")
class TenantsController {

  /** About 1 km. Where a person is must not reach an address bar, a cache or a log. */
  static final int MAX_DECIMALS = 2;

  record NearbyBody(
      UUID id, String name, String country, BranchBody nearestBranch, long distanceMetres) {

    static NearbyBody of(Nearby n) {
      return new NearbyBody(
          n.tenant().id(),
          n.tenant().name(),
          n.tenant().country(),
          BranchBody.of(n.branch()),
          Math.round(n.metres()));
    }
  }

  record NearbyList(List<NearbyBody> items) {}

  record TenantBody(UUID id, String type, String name, String country, List<BranchBody> branches) {}

  private final Tenants tenants;

  TenantsController(Tenants tenants) {
    this.tenants = tenants;
  }

  @GetMapping
  NearbyList nearby(
      @RequestParam BigDecimal latitude,
      @RequestParam BigDecimal longitude,
      @RequestParam(name = "radius_km", defaultValue = "25") int radiusKm,
      @RequestParam(defaultValue = "50") int limit) {
    Http.limit(limit, 100);
    if (radiusKm < 1 || radiusKm > 100) {
      throw new ProblemException(
          400, "VALIDATION_FAILED", "Invalid radius", "radius_km must be from 1 to 100.");
    }
    if (latitude.scale() > MAX_DECIMALS || longitude.scale() > MAX_DECIMALS) {
      throw new InvalidValue(
          "LOCATION_TOO_PRECISE", "Round the place to " + MAX_DECIMALS + " decimals.");
    }
    GeoPoint place = new GeoPoint(latitude.doubleValue(), longitude.doubleValue());
    return new NearbyList(
        tenants.nearby(place, radiusKm, limit).stream().map(NearbyBody::of).toList());
  }

  @GetMapping("/{id}")
  TenantBody get(@AuthenticationPrincipal Jwt token, @PathVariable UUID id) {
    UUID own = token == null ? null : TokenClaims.tenantId(token).orElse(null);
    Tenants.Page page = tenants.get(id, own);
    return new TenantBody(
        page.tenant().id(),
        page.tenant().type().code(),
        page.tenant().name(),
        page.tenant().country(),
        page.branches().stream().map(BranchBody::of).toList());
  }
}

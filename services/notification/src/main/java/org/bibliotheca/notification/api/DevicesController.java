package org.bibliotheca.notification.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.bibliotheca.notification.application.Devices;
import org.bibliotheca.notification.domain.Device;
import org.bibliotheca.platform.problem.ProblemException;
import org.bibliotheca.platform.security.TokenClaims;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The phones a signed-in person gets push on. Sign-in sessions are auth's, not these. */
@RestController
class DevicesController {

  record Registration(@NotNull String platform, @NotBlank @Size(max = 4096) String pushToken) {

    @Override
    public String toString() {
      return "Registration[platform=" + platform + "]"; // no token in a log by accident
    }
  }

  /** The push token is left out: the app that made it has it, and nobody else should. */
  record DeviceBody(UUID id, String platform, Instant seenAt) {

    static DeviceBody of(Device d) {
      return new DeviceBody(d.id(), d.platform().name().toLowerCase(Locale.ROOT), d.seenAt());
    }
  }

  record DeviceList(List<DeviceBody> items) {}

  private final Devices devices;
  private final Clock clock;

  DevicesController(Devices devices, Clock clock) {
    this.devices = devices;
    this.clock = clock;
  }

  @GetMapping("/v1/devices")
  DeviceList list(@AuthenticationPrincipal Jwt token) {
    return new DeviceList(
        devices.of(TokenClaims.accountId(token)).stream().map(DeviceBody::of).toList());
  }

  @PutMapping("/v1/devices/{id}")
  DeviceBody register(
      @AuthenticationPrincipal Jwt token,
      @PathVariable UUID id,
      @Valid @RequestBody Registration body) {
    Device device =
        new Device(
            id,
            TokenClaims.accountId(token),
            platform(body.platform()),
            body.pushToken(),
            clock.instant());
    devices.register(device);
    return DeviceBody.of(device);
  }

  @DeleteMapping("/v1/devices/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void remove(@AuthenticationPrincipal Jwt token, @PathVariable UUID id) {
    if (!devices.remove(TokenClaims.accountId(token), id)) {
      throw new ProblemException(
          404, "DEVICE_NOT_FOUND", "No such device", "You have no device with this ID.");
    }
  }

  private static Device.Platform platform(String code) {
    return switch (code) {
      case "android" -> Device.Platform.ANDROID;
      case "ios" -> Device.Platform.IOS;
      default ->
          throw new ProblemException(
              400, "PLATFORM_UNKNOWN", "Not a valid value", "platform must be android or ios.");
    };
  }
}

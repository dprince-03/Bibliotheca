package org.bibliotheca.platform.calls;

import java.net.URI;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * @param authUrl where service tokens come from
 * @param secret this service's own; without it nothing can be called
 * @param timeout for each request; two have to fit in the gateway's 2 seconds
 */
@ConfigurationProperties("bibliotheca.service-calls")
public record ServiceCallsProperties(
    URI authUrl, @DefaultValue("") String secret, @DefaultValue("800ms") Duration timeout) {

  @Override
  public String toString() {
    return "ServiceCallsProperties[authUrl=" + authUrl + "]"; // never the secret
  }
}

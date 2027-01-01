package org.bibliotheca.files.config;

import java.net.URI;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * bibliotheca.files in application.yaml.
 *
 * @param owners each owning service's address
 */
@ConfigurationProperties("bibliotheca.files")
public record FilesProperties(
    URI authUrl, String serviceSecret, Map<String, URI> owners, S3 storage) {

  public record S3(
      URI endpoint,
      URI publicEndpoint,
      String region,
      String accessKey,
      String secretKey,
      String quarantineBucket,
      String documentsBucket,
      boolean createBuckets) {

    @Override
    public String toString() {
      return "S3[endpoint=" + endpoint + "]"; // never its keys
    }
  }

  @Override
  public String toString() {
    return "FilesProperties[storage=" + storage + "]";
  }
}

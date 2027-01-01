package org.bibliotheca.files.config;

import java.net.URI;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.bibliotheca.files.application.Storage;
import org.bibliotheca.files.application.Storage.Area;
import org.bibliotheca.files.infrastructure.S3Storage;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.checksums.RequestChecksumCalculation;
import software.amazon.awssdk.core.checksums.ResponseChecksumValidation;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.BucketAlreadyExistsException;
import software.amazon.awssdk.services.s3.model.BucketAlreadyOwnedByYouException;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(FilesProperties.class)
class StorageConfig {

  @Bean
  S3Client s3(FilesProperties properties) {
    FilesProperties.S3 p = properties.storage();
    S3Client s3 =
        S3Client.builder()
            .endpointOverride(p.endpoint())
            .region(Region.of(p.region()))
            .credentialsProvider(credentials(p))
            .forcePathStyle(true) // buckets in the path: no DNS name for each
            // Newer S3 checksums, which not every storage server knows.
            .requestChecksumCalculation(RequestChecksumCalculation.WHEN_REQUIRED)
            .responseChecksumValidation(ResponseChecksumValidation.WHEN_REQUIRED)
            .httpClientBuilder(
                UrlConnectionHttpClient.builder()
                    .connectionTimeout(Duration.ofSeconds(1))
                    .socketTimeout(Duration.ofSeconds(10)))
            .overrideConfiguration(o -> o.apiCallTimeout(Duration.ofSeconds(15)))
            .build();
    if (p.createBuckets()) {
      for (String bucket : List.of(p.quarantineBucket(), p.documentsBucket())) {
        try {
          s3.createBucket(b -> b.bucket(bucket));
        } catch (BucketAlreadyOwnedByYouException | BucketAlreadyExistsException e) {
          // as it should be
        }
      }
    }
    return s3;
  }

  /** Signs for the address clients use, which can differ from this service's own. */
  @Bean
  S3Presigner presigner(FilesProperties properties) {
    FilesProperties.S3 p = properties.storage();
    URI address = p.publicEndpoint();
    return S3Presigner.builder()
        .endpointOverride(address)
        .region(Region.of(p.region()))
        .credentialsProvider(credentials(p))
        .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(true).build())
        .build();
  }

  @Bean
  Storage storage(S3Client s3, S3Presigner presigner, FilesProperties properties) {
    return new S3Storage(
        s3,
        presigner,
        Map.of(
            Area.QUARANTINE, properties.storage().quarantineBucket(),
            Area.DOCUMENTS, properties.storage().documentsBucket()));
  }

  private static StaticCredentialsProvider credentials(FilesProperties.S3 p) {
    if (p.accessKey().isBlank() || p.secretKey().isBlank()) {
      throw new IllegalStateException("S3_ACCESS_KEY and S3_SECRET_KEY must be set");
    }
    return StaticCredentialsProvider.create(
        AwsBasicCredentials.create(p.accessKey(), p.secretKey()));
  }
}

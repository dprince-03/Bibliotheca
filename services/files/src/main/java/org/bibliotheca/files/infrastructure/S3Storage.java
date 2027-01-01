package org.bibliotheca.files.infrastructure;

import java.net.URI;
import java.time.Duration;
import java.util.Map;
import java.util.OptionalLong;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import org.bibliotheca.files.application.Storage;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.http.SdkHttpRequest;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;
import software.amazon.awssdk.services.s3.model.S3Exception;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.PresignedGetObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedPutObjectRequest;

/** Any storage that speaks S3 (ADR 0015). */
public final class S3Storage implements Storage {

  private final S3Client s3;
  private final S3Presigner presigner;
  private final Map<Area, String> buckets;

  public S3Storage(S3Client s3, S3Presigner presigner, Map<Area, String> buckets) {
    this.s3 = s3;
    this.presigner = presigner;
    this.buckets = Map.copyOf(buckets);
  }

  @Override
  public Link uploadLink(String key, String contentType, long bytes, Duration lasts) {
    PresignedPutObjectRequest signed =
        presigner.presignPutObject(p ->
            p.signatureDuration(lasts)
                .putObjectRequest(r ->
                    r.bucket(buckets.get(Area.QUARANTINE))
                        .key(key)
                        .contentType(contentType)
                        .contentLength(bytes)));
    return new Link(uri(signed.httpRequest()), headers(signed.signedHeaders()));
  }

  @Override
  public Link downloadLink(
      Area area, String key, String contentType, String fileName, Duration lasts) {
    PresignedGetObjectRequest signed =
        presigner.presignGetObject(p ->
            p.signatureDuration(lasts)
                .getObjectRequest(r ->
                    r.bucket(buckets.get(area))
                        .key(key)
                        .responseContentType(contentType)
                        .responseCacheControl("private, no-store")
                        .responseContentDisposition("attachment; filename=\"" + fileName + "\"")));
    return new Link(uri(signed.httpRequest()), headers(signed.signedHeaders()));
  }

  @Override
  public OptionalLong size(Area area, String key) {
    return call(() -> {
      try {
        return OptionalLong.of(
            s3.headObject(r -> r.bucket(buckets.get(area)).key(key)).contentLength());
      } catch (NoSuchBucketException e) {
        throw e;
      } catch (S3Exception e) {
        if (e.statusCode() == 404) {
          return OptionalLong.empty();
        }
        throw e;
      }
    });
  }

  @Override
  public void copy(Area from, String fromKey, Area to, String toKey) {
    call(() ->
        s3.copyObject(r ->
            r.sourceBucket(buckets.get(from))
                .sourceKey(fromKey)
                .destinationBucket(buckets.get(to))
                .destinationKey(toKey)));
  }

  @Override
  public void delete(Area area, String key) {
    call(() -> s3.deleteObject(r -> r.bucket(buckets.get(area)).key(key)));
  }

  private static <T> T call(Supplier<T> work) {
    try {
      return work.get();
    } catch (SdkException e) {
      throw new Unavailable(e);
    }
  }

  private static URI uri(SdkHttpRequest request) {
    return request.getUri();
  }

  /** Every client sends the host and the length by itself, and browsers refuse to be told. */
  private static Map<String, String> headers(Map<String, java.util.List<String>> signed) {
    return signed.entrySet().stream()
        .filter(h ->
            !h.getKey().equalsIgnoreCase("host") && !h.getKey().equalsIgnoreCase("content-length"))
        .collect(Collectors.toMap(Map.Entry::getKey, h -> String.join(",", h.getValue())));
  }
}

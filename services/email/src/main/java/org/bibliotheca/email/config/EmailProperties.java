package org.bibliotheca.email.config;

import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param from who emails come from, such as {@code Bibliotheca <no-reply@example.com>}
 * @param retryDelays how long to wait before each new try
 */
@ConfigurationProperties("bibliotheca.email")
public record EmailProperties(String from, List<Duration> retryDelays) {}

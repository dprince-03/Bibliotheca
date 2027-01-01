package org.bibliotheca.platform.calls;

import java.net.http.HttpClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import tools.jackson.databind.ObjectMapper;

/** On when {@code bibliotheca.service-calls.auth-url} is set. */
@AutoConfiguration
@ConditionalOnClass(ObjectMapper.class)
@ConditionalOnProperty("bibliotheca.service-calls.auth-url")
@EnableConfigurationProperties(ServiceCallsProperties.class)
public class PlatformServiceCallsAutoConfiguration {

  @Bean
  @ConditionalOnMissingBean
  ServiceCalls serviceCalls(
      ServiceCallsProperties properties, @Value("${spring.application.name}") String service) {
    HttpClient http =
        HttpClient.newBuilder()
            .connectTimeout(properties.timeout())
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();
    return new ServiceCalls(
        http, properties.authUrl(), service, properties.secret(), properties.timeout());
  }
}

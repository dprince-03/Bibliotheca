package org.bibliotheca.files.config;

import org.bibliotheca.files.application.FileOwners;
import org.bibliotheca.files.infrastructure.HttpFileOwners;
import org.bibliotheca.platform.calls.ServiceCalls;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class OwnersConfig {

  @Bean
  FileOwners fileOwners(ServiceCalls calls, FilesProperties properties) {
    return new HttpFileOwners(calls, properties.owners());
  }
}

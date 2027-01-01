package org.bibliotheca.library.config;

import java.net.URI;
import org.bibliotheca.library.application.DocumentFiles;
import org.bibliotheca.library.application.Documents;
import org.bibliotheca.library.infrastructure.HttpDocumentFiles;
import org.bibliotheca.platform.calls.ServiceCalls;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Reaching files, and deleting documents nobody uses. */
@Configuration(proxyBeanMethods = false)
class DocumentsConfig {

  @Bean
  DocumentFiles documentFiles(
      ServiceCalls calls, @Value("${bibliotheca.library.files-url}") URI files) {
    return new HttpDocumentFiles(calls, files);
  }

  @Component
  static class DocumentSweep {

    private final Documents documents;

    DocumentSweep(Documents documents) {
      this.documents = documents;
    }

    @Scheduled(initialDelayString = "PT1M", fixedDelayString = "PT1M")
    void run() {
      documents.deleteUnused();
    }
  }
}

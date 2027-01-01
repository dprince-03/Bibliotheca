package org.bibliotheca.users.config;

import java.util.UUID;
import org.bibliotheca.users.application.StaffRoles;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Someone has to be able to make the first member of platform staff. */
@Configuration(proxyBeanMethods = false)
class PlatformAdminConfig {

  @Bean
  @ConditionalOnExpression("!'${bibliotheca.users.first-platform-admin}'.isBlank()")
  ApplicationRunner firstPlatformAdmin(
      StaffRoles roles, @Value("${bibliotheca.users.first-platform-admin}") UUID accountId) {
    return arguments -> roles.firstPlatformAdmin(accountId);
  }
}

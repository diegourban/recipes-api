package com.diegourban.recipes.adapter.in.web;

import org.springdoc.core.configuration.SpringDocConfiguration;
import org.springdoc.core.properties.SpringDocConfigProperties;
import org.springdoc.core.providers.ObjectMapperProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Serves Swagger UI for the hand-written contract while springdoc's introspected API docs are
 * disabled ({@code springdoc.api-docs.enabled=false}). Without these beans springdoc switches off
 * Swagger UI as well; see the springdoc FAQ on using Swagger UI with a static OpenAPI file.
 */
@Configuration(proxyBeanMethods = false)
class ApiDocumentationConfiguration {

  @Bean
  SpringDocConfiguration springDocConfiguration() {
    return new SpringDocConfiguration();
  }

  @Bean
  SpringDocConfigProperties springDocConfigProperties() {
    return new SpringDocConfigProperties();
  }

  @Bean
  ObjectMapperProvider objectMapperProvider(SpringDocConfigProperties properties) {
    return new ObjectMapperProvider(properties);
  }
}

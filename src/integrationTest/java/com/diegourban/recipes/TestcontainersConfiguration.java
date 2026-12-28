package com.diegourban.recipes;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/** Real PostgreSQL for integration tests, matching the engine used in production and locally. */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

  /** Same image as {@code compose.yaml}; bump both together. */
  static final String POSTGRES_IMAGE = "postgres:18-alpine";

  @Bean
  @ServiceConnection
  PostgreSQLContainer postgres() {
    return new PostgreSQLContainer(DockerImageName.parse(POSTGRES_IMAGE));
  }
}

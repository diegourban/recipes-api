package com.diegourban.recipes;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalManagementPort;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;

/** Operational endpoints live on the management port, apart from the API. */
@IntegrationTest
class OperationalEndpointsIT {

  @LocalManagementPort int managementPort;
  @Autowired RestTestClient api;

  private RestTestClient client;

  @BeforeEach
  void bindToTheManagementPort() {
    client = RestTestClient.bindToServer().baseUrl("http://localhost:" + managementPort).build();
  }

  @Test
  void operationalEndpointsAreNotOnTheApiPort() {
    api.get().uri("/actuator/health").exchange().expectStatus().isNotFound();
  }

  @ParameterizedTest
  @ValueSource(
      strings = {"/actuator/health", "/actuator/health/liveness", "/actuator/health/readiness"})
  void healthEndpointsReportUp(String path) {
    client
        .get()
        .uri(path)
        .exchange()
        .expectStatus()
        .isOk()
        .expectBody()
        .jsonPath("$.status")
        .isEqualTo("UP");
  }

  @Test
  void infoExposesBuildDetails() {
    client
        .get()
        .uri("/actuator/info")
        .exchange()
        .expectStatus()
        .isOk()
        .expectBody()
        .jsonPath("$.build.artifact")
        .isEqualTo("recipes-api");
  }

  @Test
  void prometheusExposesMetrics() {
    client
        .get()
        .uri("/actuator/prometheus")
        .accept(MediaType.TEXT_PLAIN)
        .exchange()
        .expectStatus()
        .isOk()
        .expectBody(String.class)
        .value(body -> assertThat(body).contains("jvm_threads"));
  }

  @ParameterizedTest
  @ValueSource(strings = {"/actuator/env", "/actuator/beans", "/actuator/configprops"})
  void sensitiveActuatorEndpointsAreNotExposed(String path) {
    client.get().uri(path).exchange().expectStatus().isNotFound();
  }
}

package com.diegourban.recipes;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;

@IntegrationTest
class ApiDocumentationIT {

  private static final String CONTRACT = "/openapi/recipes-api.yaml";

  @Autowired RestTestClient client;

  @Test
  void servesTheHandWrittenContract() {
    client
        .get()
        .uri(CONTRACT)
        .exchange()
        .expectStatus()
        .isOk()
        .expectBody(String.class)
        .value(body -> assertThat(body).contains("title: Recipes API"));
  }

  @Test
  void theContractIsServedAsYamlSoBrowsersShowIt() {
    client
        .get()
        .uri(CONTRACT)
        .exchange()
        .expectStatus()
        .isOk()
        .expectHeader()
        .contentTypeCompatibleWith(MediaType.parseMediaType("application/yaml"));
  }

  @Test
  void swaggerUiLoadsTheHandWrittenContract() {
    client.get().uri("/swagger-ui/index.html").exchange().expectStatus().isOk();

    client
        .get()
        .uri("/swagger-ui/swagger-initializer.js")
        .exchange()
        .expectStatus()
        .isOk()
        .expectBody(String.class)
        .value(script -> assertThat(script).contains(CONTRACT));
  }

  @Test
  void doesNotPublishAContractIntrospectedFromTheCode() {
    client.get().uri("/v3/api-docs").exchange().expectStatus().isNotFound();
  }
}

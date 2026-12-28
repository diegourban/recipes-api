package com.diegourban.recipes;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;

@IntegrationTest
class ErrorHandlingIT {

  @Autowired RestTestClient client;

  /** {@code type} is omitted when it is {@code about:blank}, as RFC 9457 section 3.1.1 allows. */
  @Test
  void unknownPathReturnsProblemDetails() {
    client
        .get()
        .uri("/does-not-exist")
        .accept(MediaType.APPLICATION_JSON)
        .exchange()
        .expectStatus()
        .isNotFound()
        .expectHeader()
        .contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
        .expectBody()
        .jsonPath("$.status")
        .isEqualTo(404)
        .jsonPath("$.title")
        .isEqualTo("Not Found")
        .jsonPath("$.detail")
        .exists()
        .jsonPath("$.type")
        .doesNotExist();
  }
}

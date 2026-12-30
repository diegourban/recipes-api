package com.diegourban.recipes;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;

@IntegrationTest
class RecipeNameUniquenessIT {

  @Autowired RestTestClient client;

  @Test
  void aRecipeCannotTakeANameAlreadyInTheCollectionIgnoringCaseAndSurroundingSpaces() {
    var name = "Lasagne " + UUID.randomUUID();
    add(name).expectStatus().isCreated();

    add("  " + name.toUpperCase() + " ")
        .expectStatus()
        .isEqualTo(HttpStatus.CONFLICT)
        .expectHeader()
        .contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
        .expectBody()
        .jsonPath("$.status")
        .isEqualTo(409)
        .jsonPath("$.detail")
        .value(String.class, detail -> assertThat(detail).containsIgnoringCase(name));
  }

  @Test
  void concurrentAddsWithTheSameNameLetExactlyOneSucceed() throws Exception {
    var name = "Race " + UUID.randomUUID();
    Callable<Integer> addOnce = () -> add(name).returnResult().getStatus().value();

    List<Integer> statuses;
    try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
      var futures = executor.invokeAll(IntStream.range(0, 10).mapToObj(i -> addOnce).toList());
      statuses = futures.stream().map(f -> f.resultNow()).toList();
    }

    assertThat(statuses).containsOnly(201, 409);
    assertThat(statuses).filteredOn(status -> status == 201).hasSize(1);
  }

  private RestTestClient.ResponseSpec add(String name) {
    return client
        .post()
        .uri("/recipes")
        .contentType(MediaType.APPLICATION_JSON)
        .body(
            Map.of(
                "name",
                name,
                "vegetarian",
                true,
                "servings",
                4,
                "ingredients",
                List.of(Map.of("name", "pasta sheets")),
                "instructions",
                "Layer and bake."))
        .exchange();
  }
}

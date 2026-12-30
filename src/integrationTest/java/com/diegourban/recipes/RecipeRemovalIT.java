package com.diegourban.recipes;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.client.RestTestClient;

@IntegrationTest
class RecipeRemovalIT {

  @Autowired RestTestClient client;
  @Autowired JdbcClient jdbc;

  @Test
  void aRemovedRecipeIsGoneWithItsIngredients() {
    var ingredient = "saffron " + UUID.randomUUID();
    var location =
        client
            .post()
            .uri("/recipes")
            .contentType(MediaType.APPLICATION_JSON)
            .body(
                Map.of(
                    "name",
                    "Paella " + UUID.randomUUID(),
                    "vegetarian",
                    false,
                    "servings",
                    6,
                    "ingredients",
                    List.of(Map.of("name", ingredient), Map.of("name", "rice")),
                    "instructions",
                    "Cook the rice with saffron."))
            .exchange()
            .expectStatus()
            .isCreated()
            .returnResult()
            .getResponseHeaders()
            .getLocation();

    client.delete().uri(location).exchange().expectStatus().isNoContent();

    client.get().uri(location).exchange().expectStatus().isNotFound();
    // Ingredients have no API of their own, so their removal can only be seen in the database.
    assertThat(ingredientRowsNamed(ingredient)).isZero();
  }

  @Test
  void removingAnUnknownRecipeIsNotFound() {
    client
        .delete()
        .uri("/recipes/{id}", UUID.randomUUID())
        .exchange()
        .expectStatus()
        .isNotFound()
        .expectHeader()
        .contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON);
  }

  @Test
  void removingWithAMalformedIdIsABadRequest() {
    client
        .delete()
        .uri("/recipes/not-a-uuid")
        .exchange()
        .expectStatus()
        .isBadRequest()
        .expectHeader()
        .contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON);
  }

  private long ingredientRowsNamed(String name) {
    return jdbc.sql("select count(*) from ingredient where name = :name")
        .param("name", name)
        .query(Long.class)
        .single();
  }
}

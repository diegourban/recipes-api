package com.diegourban.recipes;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.web.util.UriComponentsBuilder;

@IntegrationTest
class RecipeInstructionsSearchIT {

  @Autowired RestTestClient client;
  @Autowired JdbcClient jdbc;

  @BeforeEach
  void startWithAKnownCollection() {
    TestCollection.empty(jdbc);
    add("Roast potatoes", true, "potatoes", "Preheat the OVEN to 220C and roast.");
    add("Gratin", true, "potatoes", "Layer in an ovenproof dish.");
    add("Salmon traybake", false, "salmon", "Bake in the oven for 20 minutes.");
    add("Green salad", true, "lettuce", "Toss everything together.");
    add("Sourdough", true, "flour", "Bake at 100% hydration.");
    add("Bread", true, "flour", "Bake at 1000 degrees.");
    add("Escaped", true, "salt", "Mark the tin with a back\\slash.");
    add("Unescaped", true, "salt", "Mark the tin with a backslash.");
  }

  @Test
  void instructionsTextMatchesAnywhereIgnoringCase() {
    expectNames(
        uri().queryParam("instructions", "oven"), "Gratin", "Roast potatoes", "Salmon traybake");
  }

  @Test
  void wildcardCharactersInTheTextAreMatchedLiterally() {
    expectNames(uri().queryParam("instructions", "100%"), "Sourdough");
    expectNames(uri().queryParam("instructions", "in_the"));
    expectNames(uri().queryParam("instructions", "k\\s"), "Escaped");
  }

  @Test
  void instructionsTextCombinesWithTheOtherCriteria() {
    expectNames(
        uri().queryParam("instructions", "oven").queryParam("excludeIngredient", "salmon"),
        "Gratin",
        "Roast potatoes");
    expectNames(
        uri().queryParam("instructions", "oven").queryParam("vegetarian", false),
        "Salmon traybake");
  }

  @Test
  void instructionsTextOutsideThreeToTwoHundredCharactersIsABadRequest() {
    for (var text : List.of(" ", "ov", "i".repeat(201))) {
      client
          .get()
          .uri(uri().queryParam("instructions", text).build().toUri())
          .exchange()
          .expectStatus()
          .isBadRequest()
          .expectHeader()
          .contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
          .expectBody()
          .jsonPath("$.errors[0].field")
          .isEqualTo("instructions");
    }
  }

  private static UriComponentsBuilder uri() {
    return UriComponentsBuilder.fromPath("/recipes").encode();
  }

  private void expectNames(UriComponentsBuilder uri, String... names) {
    client
        .get()
        .uri(uri.build().toUri())
        .exchange()
        .expectStatus()
        .isOk()
        .expectBody()
        .jsonPath("$.content[*].name")
        .isEqualTo(List.of(names));
  }

  private void add(String name, boolean vegetarian, String ingredient, String instructions) {
    client
        .post()
        .uri("/recipes")
        .contentType(MediaType.APPLICATION_JSON)
        .body(
            Map.of(
                "name", name,
                "vegetarian", vegetarian,
                "servings", 4,
                "ingredients", List.of(Map.of("name", ingredient)),
                "instructions", instructions))
        .exchange()
        .expectStatus()
        .isCreated();
  }
}

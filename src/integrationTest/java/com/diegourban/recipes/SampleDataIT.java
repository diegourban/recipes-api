package com.diegourban.recipes;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.client.RestTestClient;

/**
 * The sample Recipes loaded by the {@code demo} Liquibase context, and the brief's example searches
 * against them, as the README shows. This is the one integration test that switches the context on;
 * it runs with its own database, so every other test still starts without sample data.
 */
@IntegrationTest
@TestPropertySource(properties = "spring.liquibase.contexts=default,demo")
class SampleDataIT {

  @Autowired RestTestClient client;

  /** The fixed public ids in the sample-data changeset. */
  private static final List<String> SAMPLE_IDS =
      List.of(
          "8f1c2a10-0001-4c6e-9a01-000000000001",
          "8f1c2a10-0002-4c6e-9a01-000000000002",
          "8f1c2a10-0003-4c6e-9a01-000000000003",
          "8f1c2a10-0004-4c6e-9a01-000000000004",
          "8f1c2a10-0005-4c6e-9a01-000000000005",
          "8f1c2a10-0006-4c6e-9a01-000000000006",
          "8f1c2a10-0007-4c6e-9a01-000000000007",
          "8f1c2a10-0008-4c6e-9a01-000000000008");

  @Test
  void eightSampleRecipesAreLoaded() {
    for (var id : SAMPLE_IDS) {
      client.get().uri("/recipes/{id}", id).exchange().expectStatus().isOk();
    }
  }

  @Test
  void recipesCanStillBeAddedAfterTheSampleData() {
    for (int i = 0; i < 3; i++) {
      client
          .post()
          .uri("/recipes")
          .contentType(MediaType.APPLICATION_JSON)
          .body(
              Map.of(
                  "name",
                  "Added after samples " + i,
                  // Matches none of the example searches, so test order doesn't matter.
                  "vegetarian",
                  false,
                  "servings",
                  2,
                  "ingredients",
                  List.of(Map.of("name", "rice")),
                  "instructions",
                  "Boil."))
          .exchange()
          .expectStatus()
          .isCreated();
    }
  }

  @Test
  void allVegetarianRecipes() {
    expectNames(
        "/recipes?vegetarian=true",
        "Greek salad",
        "Patatas bravas",
        "Potato leek soup",
        "Roasted vegetable lasagne");
  }

  @Test
  void recipesThatCanServeFourPersonsAndHavePotatoesAsAnIngredient() {
    expectNames(
        "/recipes?servings=4&includeIngredient=potatoes",
        "Cottage pie",
        "Potato leek soup",
        "Smoked salmon and potato gratin");
  }

  @Test
  void recipesWithoutSalmonAsAnIngredientThatHaveOvenInTheInstructions() {
    expectNames(
        "/recipes?excludeIngredient=salmon&instructions=oven",
        "Cottage pie",
        "Roasted vegetable lasagne");
  }

  private void expectNames(String uri, String... names) {
    client
        .get()
        .uri(uri)
        .exchange()
        .expectStatus()
        .isOk()
        .expectBody()
        .jsonPath("$.content[*].name")
        .isEqualTo(List.of(names));
  }
}

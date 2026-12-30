package com.diegourban.recipes;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.client.RestTestClient;

/** The example searches from the brief, word for word, against data seeded here. */
@IntegrationTest
class BriefExampleSearchesIT {

  @Autowired RestTestClient client;
  @Autowired JdbcClient jdbc;

  @BeforeEach
  void startWithAKnownCollection() {
    TestCollection.empty(jdbc);
    add("Potato leek soup", true, 4, "Simmer on the hob and blend.", "potatoes", "leek");
    add("Cottage pie", false, 4, "Bake in the oven at 200C.", "beef mince", "potatoes");
    add("Salmon gratin", false, 4, "Bake in the oven.", "smoked salmon", "potatoes");
    add("Patatas bravas", true, 2, "Fry until crisp.", "potatoes", "paprika");
    add("Vegetable lasagne", true, 6, "Bake in a hot oven.", "courgette", "lasagne sheets");
    add("Chicken curry", false, 4, "Simmer for 30 minutes.", "chicken", "tomatoes");
  }

  @Test
  void allVegetarianRecipes() {
    expectNames(
        "/recipes?vegetarian=true", "Patatas bravas", "Potato leek soup", "Vegetable lasagne");
  }

  @Test
  void recipesThatCanServeFourPersonsAndHavePotatoesAsAnIngredient() {
    expectNames(
        "/recipes?servings=4&includeIngredient=potatoes",
        "Cottage pie",
        "Potato leek soup",
        "Salmon gratin");
  }

  @Test
  void recipesWithoutSalmonAsAnIngredientThatHaveOvenInTheInstructions() {
    expectNames(
        "/recipes?excludeIngredient=salmon&instructions=oven", "Cottage pie", "Vegetable lasagne");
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

  private void add(
      String name, boolean vegetarian, int servings, String instructions, String... ingredients) {
    client
        .post()
        .uri("/recipes")
        .contentType(MediaType.APPLICATION_JSON)
        .body(
            Map.of(
                "name", name,
                "vegetarian", vegetarian,
                "servings", servings,
                "ingredients", Arrays.stream(ingredients).map(i -> Map.of("name", i)).toList(),
                "instructions", instructions))
        .exchange()
        .expectStatus()
        .isCreated();
  }
}

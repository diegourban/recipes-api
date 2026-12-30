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
import org.springframework.web.util.UriComponentsBuilder;

@IntegrationTest
class RecipeIngredientSearchIT {

  @Autowired RestTestClient client;
  @Autowired JdbcClient jdbc;

  @BeforeEach
  void startWithAKnownCollection() {
    TestCollection.empty(jdbc);
    add("Potato salad", true, 6, "Baby Potatoes", "mayonnaise");
    add("Potato leek soup", true, "potatoes", "leek");
    add("Salmon bake", false, "smoked salmon", "potatoes");
    add("Chocolate mousse", true, "50% dark chocolate", "eggs");
    add("Chocolate cake", true, "500 g chocolate", "flour");
    add("Odd names", true, "a_b", "back\\slash");
    add("Other odd names", true, "axb", "backslash");
    add("Seasoned stew", false, 6, "salt, to taste", "beef");
    add("Oxtail stew", false, "oxtail", "red wine");
  }

  @Test
  void anIncludedIngredientMatchesPartOfAnIngredientNameIgnoringCase() {
    expectNames(
        uri().queryParam("includeIngredient", "POTATO"),
        "Potato leek soup",
        "Potato salad",
        "Salmon bake");
  }

  @Test
  void everyIncludedIngredientMustBePresent() {
    expectNames(uri().queryParam("includeIngredient", "potato", "leek"), "Potato leek soup");
  }

  @Test
  void noExcludedIngredientMayBePresent() {
    expectNames(
        uri().queryParam("includeIngredient", "potato").queryParam("excludeIngredient", "salmon"),
        "Potato leek soup",
        "Potato salad");
  }

  @Test
  void wildcardCharactersInATermAreMatchedLiterally() {
    expectNames(uri().queryParam("includeIngredient", "50%"), "Chocolate mousse");
    expectNames(uri().queryParam("includeIngredient", "a_b"), "Odd names");
    expectNames(uri().queryParam("includeIngredient", "k\\s"), "Odd names");
  }

  /** One- and two-character terms are valid; they just can't use the search index. */
  @Test
  void veryShortTermsStillMatch() {
    expectNames(uri().queryParam("includeIngredient", "ox"), "Oxtail stew");
    expectNames(uri().queryParam("includeIngredient", "x"), "Other odd names", "Oxtail stew");
  }

  @Test
  void aCommaIsPartOfTheTermNotASeparator() {
    expectNames(uri().queryParam("includeIngredient", "salt, to taste"), "Seasoned stew");
    expectNames(uri().queryParam("includeIngredient", "potatoes, leek"));
  }

  @Test
  void includingAndExcludingTheSameIngredientGivesAnEmptyPage() {
    client
        .get()
        .uri(
            uri()
                .queryParam("includeIngredient", "salmon")
                .queryParam("excludeIngredient", "salmon")
                .build()
                .toUri())
        .exchange()
        .expectStatus()
        .isOk()
        .expectBody()
        .jsonPath("$.content")
        .isEmpty()
        .jsonPath("$.totalElements")
        .isEqualTo(0);
  }

  @Test
  void ingredientCriteriaCombineWithTheOthers() {
    expectNames(
        uri().queryParam("includeIngredient", "potato").queryParam("vegetarian", false),
        "Salmon bake");
    expectNames(
        uri().queryParam("excludeIngredient", "beef").queryParam("servings", 6), "Potato salad");
  }

  @Test
  void blankOrOverlongTermsAreABadRequest() {
    client
        .get()
        .uri(
            uri()
                .queryParam("includeIngredient", " ")
                .queryParam("excludeIngredient", "x".repeat(101))
                .build()
                .toUri())
        .exchange()
        .expectStatus()
        .isBadRequest()
        .expectHeader()
        .contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
        .expectBody()
        .jsonPath("$.errors[*].field")
        .isEqualTo(List.of("includeIngredient[0]", "excludeIngredient[0]"));
  }

  private static UriComponentsBuilder uri() {
    return UriComponentsBuilder.fromPath("/recipes").encode();
  }

  private void expectNames(UriComponentsBuilder query, String... names) {
    client
        .get()
        .uri(query.build().toUri())
        .exchange()
        .expectStatus()
        .isOk()
        .expectBody()
        .jsonPath("$.content[*].name")
        .isEqualTo(List.of(names));
  }

  private void add(String name, boolean vegetarian, String... ingredients) {
    add(name, vegetarian, 4, ingredients);
  }

  private void add(String name, boolean vegetarian, int servings, String... ingredients) {
    client
        .post()
        .uri("/recipes")
        .contentType(MediaType.APPLICATION_JSON)
        .body(
            Map.of(
                "name",
                name,
                "vegetarian",
                vegetarian,
                "servings",
                servings,
                "ingredients",
                Arrays.stream(ingredients).map(i -> Map.of("name", i)).toList(),
                "instructions",
                "Cook."))
        .exchange()
        .expectStatus()
        .isCreated();
  }
}

package com.diegourban.recipes;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.client.RestTestClient;

@IntegrationTest
class RecipeSearchIT {

  @Autowired RestTestClient client;
  @Autowired JdbcClient jdbc;

  @BeforeEach
  void startWithAKnownCollection() {
    TestCollection.empty(jdbc);
    add("Vegetable curry", true, 4);
    add("Chicken curry", false, 4);
    add("Vegetable soup", true, 2);
    add("Beef stew", false, 6);
  }

  @Test
  void vegetarianRecipesCanBeSearchedForOrLeftOut() {
    expectNames("/recipes?vegetarian=true", "Vegetable curry", "Vegetable soup");
    expectNames("/recipes?vegetarian=false", "Beef stew", "Chicken curry");
  }

  @Test
  void servingsMatchExactly() {
    expectNames("/recipes?servings=4", "Chicken curry", "Vegetable curry");
  }

  @Test
  void criteriaCombineWithAnd() {
    expectNames("/recipes?vegetarian=true&servings=4", "Vegetable curry");
  }

  @Test
  void criteriaStillComeSortedAndPaged() {
    client
        .get()
        .uri("/recipes?servings=4&page=1&size=1")
        .exchange()
        .expectStatus()
        .isOk()
        .expectBody()
        .jsonPath("$.content[*].name")
        .isEqualTo(List.of("Vegetable curry"))
        .jsonPath("$.totalElements")
        .isEqualTo(2)
        .jsonPath("$.totalPages")
        .isEqualTo(2);
  }

  @Test
  void invalidCriteriaAreABadRequest() {
    for (var query :
        List.of("vegetarian=maybe", "servings=0", "servings=101", "servings=abc", "page=abc")) {
      client
          .get()
          .uri("/recipes?" + query)
          .exchange()
          .expectStatus()
          .isBadRequest()
          .expectHeader()
          .contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
          .expectBody()
          .jsonPath("$.errors[0].field")
          .isEqualTo(query.substring(0, query.indexOf('=')))
          .jsonPath("$.errors[0].message")
          .isNotEmpty();
    }
  }

  @Test
  void everyInvalidCriterionAndPagingParameterIsReportedTogether() {
    client
        .get()
        .uri("/recipes?servings=0&size=500&page=-1")
        .exchange()
        .expectStatus()
        .isBadRequest()
        .expectBody()
        .jsonPath("$.errors[*].field")
        .isEqualTo(List.of("servings", "page", "size"));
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

  private void add(String name, boolean vegetarian, int servings) {
    client
        .post()
        .uri("/recipes")
        .contentType(MediaType.APPLICATION_JSON)
        .body(
            Map.of(
                "name", name,
                "vegetarian", vegetarian,
                "servings", servings,
                "ingredients", List.of(Map.of("name", "salt")),
                "instructions", "Cook."))
        .exchange()
        .expectStatus()
        .isCreated();
  }
}

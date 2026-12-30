package com.diegourban.recipes;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;

@IntegrationTest
class RecipeErrorsIT {

  @Autowired RestTestClient client;

  @Test
  void fetchingAnUnknownRecipeIsNotFound() {
    client
        .get()
        .uri("/recipes/{id}", UUID.randomUUID())
        .exchange()
        .expectStatus()
        .isNotFound()
        .expectHeader()
        .contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
        .expectBody()
        .jsonPath("$.status")
        .isEqualTo(404);
  }

  @Test
  void aMalformedIdIsABadRequest() {
    client
        .get()
        .uri("/recipes/not-a-uuid")
        .exchange()
        .expectStatus()
        .isBadRequest()
        .expectHeader()
        .contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON);
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("invalidRecipes")
  void anInvalidRecipeIsRejectedWithTheOffendingField(
      String description, Map<String, Object> overrides, String field) {
    var body = new HashMap<String, Object>(validRecipe());
    body.putAll(overrides);
    overrides.forEach((key, value) -> {
      if (value == null) {
        body.remove(key);
      }
    });

    client
        .post()
        .uri("/recipes")
        .contentType(MediaType.APPLICATION_JSON)
        .body(body)
        .exchange()
        .expectStatus()
        .isBadRequest()
        .expectHeader()
        .contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
        .expectBody()
        .jsonPath("$.status")
        .isEqualTo(400)
        .jsonPath("$.errors[?(@.field == '%s')].message".formatted(field))
        .isNotEmpty();
  }

  static Stream<Arguments> invalidRecipes() {
    var tooManyIngredients =
        IntStream.rangeClosed(1, 101).mapToObj(i -> Map.of("name", "ingredient " + i)).toList();
    return Stream.of(
        Arguments.of("missing name", nullValue("name"), "name"),
        Arguments.of("blank name", Map.of("name", "   "), "name"),
        Arguments.of("name too long", Map.of("name", "n".repeat(201)), "name"),
        Arguments.of("missing vegetarian", nullValue("vegetarian"), "vegetarian"),
        Arguments.of("zero servings", Map.of("servings", 0), "servings"),
        Arguments.of("too many servings", Map.of("servings", 101), "servings"),
        Arguments.of("no ingredients", Map.of("ingredients", List.of()), "ingredients"),
        Arguments.of(
            "too many ingredients", Map.of("ingredients", tooManyIngredients), "ingredients"),
        Arguments.of(
            "blank ingredient name",
            Map.of("ingredients", List.of(Map.of("name", "  "))),
            "ingredients[0].name"),
        Arguments.of(
            "quantity too long",
            Map.of("ingredients", List.of(Map.of("name", "salt", "quantity", "q".repeat(51)))),
            "ingredients[0].quantity"),
        Arguments.of(
            "duplicate ingredient names",
            Map.of("ingredients", List.of(Map.of("name", "Salt"), Map.of("name", "salt"))),
            "ingredients[1].name"),
        Arguments.of(
            "null ingredient",
            Map.of("ingredients", java.util.Arrays.asList((Object) null)),
            "ingredients[0]"),
        Arguments.of("blank instructions", Map.of("instructions", " "), "instructions"),
        Arguments.of(
            "instructions too long", Map.of("instructions", "i".repeat(10_001)), "instructions"));
  }

  @Test
  void everyInvalidFieldIsReportedTogether() {
    var body = new HashMap<String, Object>(validRecipe());
    body.put("name", "n".repeat(201));
    body.put("servings", 0);
    body.put("ingredients", List.of(Map.of("name", "Salt"), Map.of("name", "salt")));

    client
        .post()
        .uri("/recipes")
        .contentType(MediaType.APPLICATION_JSON)
        .body(body)
        .exchange()
        .expectStatus()
        .isBadRequest()
        .expectBody()
        .jsonPath("$.errors[*].field")
        .isEqualTo(List.of("name", "servings", "ingredients[1].name"));
  }

  @Test
  void textIsTrimmedBeforeItsLengthIsChecked() {
    var body = new HashMap<String, Object>(validRecipe());
    var name = UUID.randomUUID() + "n".repeat(164);
    body.put("name", "  " + name + "  ");

    client
        .post()
        .uri("/recipes")
        .contentType(MediaType.APPLICATION_JSON)
        .body(body)
        .exchange()
        .expectStatus()
        .isCreated()
        .expectBody()
        .jsonPath("$.name")
        .isEqualTo(name);
  }

  @Test
  void anUnreadableBodyIsABadRequest() {
    client
        .post()
        .uri("/recipes")
        .contentType(MediaType.APPLICATION_JSON)
        .body("{\"name\": \"Stew\", \"vegetarian\": \"maybe\"}")
        .exchange()
        .expectStatus()
        .isBadRequest()
        .expectHeader()
        .contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON);
  }

  private static Map<String, Object> validRecipe() {
    return Map.of(
        "name",
        "Stew " + UUID.randomUUID(),
        "vegetarian",
        false,
        "servings",
        4,
        "ingredients",
        List.of(Map.of("name", "beef", "quantity", "1 kg")),
        "instructions",
        "Simmer for two hours.");
  }

  private static Map<String, Object> nullValue(String key) {
    var map = new HashMap<String, Object>();
    map.put(key, null);
    return map;
  }
}

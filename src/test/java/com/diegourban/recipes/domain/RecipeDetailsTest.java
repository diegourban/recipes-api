package com.diegourban.recipes.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.Test;

class RecipeDetailsTest {

  private static final List<Ingredient> POTATOES = List.of(new Ingredient("potatoes", "500 g"));

  @Test
  void trimsTextFields() {
    var details =
        new RecipeDetails(
            "  Mashed potatoes ",
            true,
            4,
            List.of(new Ingredient(" potatoes ", " 500 g ")),
            "  Boil and mash. ");

    assertThat(details.name()).isEqualTo("Mashed potatoes");
    assertThat(details.ingredients()).containsExactly(new Ingredient("potatoes", "500 g"));
    assertThat(details.instructions()).isEqualTo("Boil and mash.");
  }

  @Test
  void treatsABlankQuantityAsAbsent() {
    assertThat(new Ingredient("salt", "  ").quantity()).isNull();
  }

  @Test
  void rejectsABlankName() {
    assertThatThrownBy(() -> new RecipeDetails("   ", true, 4, POTATOES, "Boil."))
        .isInstanceOfSatisfying(
            InvalidRecipeException.class,
            e ->
                assertThat(e.violations())
                    .containsExactly(new Violation("name", "must not be blank")));
  }

  @Test
  void rejectsServingsOutsideOneToOneHundred() {
    assertThatThrownBy(() -> new RecipeDetails("Stew", false, 0, POTATOES, "Simmer."))
        .isInstanceOfSatisfying(
            InvalidRecipeException.class,
            e ->
                assertThat(e.violations())
                    .extracting(Violation::field)
                    .containsExactly("servings"));
    assertThatThrownBy(() -> new RecipeDetails("Stew", false, 101, POTATOES, "Simmer."))
        .isInstanceOf(InvalidRecipeException.class);
  }

  @Test
  void requiresBetweenOneAndOneHundredIngredients() {
    assertThatThrownBy(() -> new RecipeDetails("Stew", false, 4, List.of(), "Simmer."))
        .isInstanceOfSatisfying(
            InvalidRecipeException.class,
            e ->
                assertThat(e.violations())
                    .extracting(Violation::field)
                    .containsExactly("ingredients"));

    var tooMany =
        java.util.stream.IntStream.rangeClosed(1, 101)
            .mapToObj(i -> new Ingredient("ingredient " + i, null))
            .toList();
    assertThatThrownBy(() -> new RecipeDetails("Stew", false, 4, tooMany, "Simmer."))
        .isInstanceOf(InvalidRecipeException.class);
  }

  @Test
  void rejectsOverLongFields() {
    var ingredients = List.of(new Ingredient("x".repeat(101), "y".repeat(51)));

    assertThatThrownBy(
            () -> new RecipeDetails("n".repeat(201), false, 4, ingredients, "i".repeat(10_001)))
        .isInstanceOfSatisfying(
            InvalidRecipeException.class,
            e ->
                assertThat(e.violations())
                    .extracting(Violation::field)
                    .containsExactlyInAnyOrder(
                        "name", "ingredients[0].name", "ingredients[0].quantity", "instructions"));
  }

  @Test
  void rejectsIngredientNamesRepeatedIgnoringCase() {
    var ingredients = List.of(new Ingredient("Salt", null), new Ingredient(" salt ", "a pinch"));

    assertThatThrownBy(() -> new RecipeDetails("Stew", false, 4, ingredients, "Simmer."))
        .isInstanceOfSatisfying(
            InvalidRecipeException.class,
            e ->
                assertThat(e.violations())
                    .containsExactly(
                        new Violation("ingredients[1].name", "duplicates another ingredient")));
  }

  @Test
  void reportsMissingValuesTogetherWithEveryOtherBrokenRule() {
    var ingredients = java.util.Arrays.asList(new Ingredient("salt", null), null);

    assertThatThrownBy(() -> RecipeDetails.of("n".repeat(201), null, null, ingredients, " "))
        .isInstanceOfSatisfying(
            InvalidRecipeException.class,
            e ->
                assertThat(e.violations())
                    .containsExactlyInAnyOrder(
                        new Violation("name", "must be at most 200 characters"),
                        new Violation("vegetarian", "must not be null"),
                        new Violation("servings", "must not be null"),
                        new Violation("ingredients[1]", "must not be null"),
                        new Violation("instructions", "must not be blank")));
  }

  @Test
  void trimsBeforeCheckingLengths() {
    var details =
        RecipeDetails.of(
            " " + "n".repeat(200) + " ",
            true,
            4,
            List.of(new Ingredient(" " + "x".repeat(100) + " ", " " + "q".repeat(50) + " ")),
            " Boil. ");

    assertThat(details.name()).hasSize(200);
    assertThat(details.ingredients().getFirst().name()).hasSize(100);
  }

  @Test
  void missingIngredientsCountAsNone() {
    assertThatThrownBy(() -> RecipeDetails.of("Stew", false, 4, null, "Simmer."))
        .isInstanceOfSatisfying(
            InvalidRecipeException.class,
            e ->
                assertThat(e.violations())
                    .extracting(Violation::field)
                    .containsExactly("ingredients"));
  }

  @Test
  void acceptsValuesAtTheLimits() {
    var ingredients =
        java.util.stream.IntStream.rangeClosed(1, 100)
            .mapToObj(i -> new Ingredient("i" + i + "x".repeat(96), "q".repeat(50)))
            .toList();

    var details = new RecipeDetails("n".repeat(200), true, 100, ingredients, "i".repeat(10_000));

    assertThat(details.ingredients()).hasSize(100);
  }
}

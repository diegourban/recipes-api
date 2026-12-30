package com.diegourban.recipes.domain;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * The part of a Recipe its author provides: everything except identity, timestamps and version.
 * Text is trimmed, then every rule is checked; all violations are reported together. This is the
 * only place the limits are enforced; the API contract documents them.
 */
public record RecipeDetails(
    String name,
    boolean vegetarian,
    int servings,
    List<Ingredient> ingredients,
    String instructions) {

  public static final int MAX_NAME_LENGTH = 200;
  public static final int MIN_SERVINGS = 1;
  public static final int MAX_SERVINGS = 100;
  public static final int MIN_INGREDIENTS = 1;
  public static final int MAX_INGREDIENTS = 100;
  public static final int MAX_INGREDIENT_NAME_LENGTH = 100;
  public static final int MAX_QUANTITY_LENGTH = 50;
  public static final int MAX_INSTRUCTIONS_LENGTH = 10_000;

  private static final String NOT_NULL = "must not be null";

  public RecipeDetails {
    name = Text.trim(name);
    instructions = Text.trim(instructions);
    throwIfInvalid(name, vegetarian, servings, ingredients, instructions);
    ingredients = List.copyOf(ingredients);
  }

  /**
   * Builds details from input that may be incomplete, such as a client request. Missing values are
   * reported together with every other broken rule.
   *
   * @throws InvalidRecipeException listing every violation
   */
  public static RecipeDetails of(
      String name,
      Boolean vegetarian,
      Integer servings,
      List<Ingredient> ingredients,
      String instructions) {
    throwIfInvalid(Text.trim(name), vegetarian, servings, ingredients, Text.trim(instructions));
    return new RecipeDetails(name, vegetarian, servings, ingredients, instructions);
  }

  private static void throwIfInvalid(
      String name,
      Boolean vegetarian,
      Integer servings,
      List<Ingredient> ingredients,
      String instructions) {
    var violations = new ArrayList<Violation>();
    checkText(violations, "name", name, MAX_NAME_LENGTH);
    if (vegetarian == null) {
      violations.add(new Violation("vegetarian", NOT_NULL));
    }
    checkServings(violations, servings);
    checkIngredients(violations, ingredients == null ? List.of() : ingredients);
    checkText(violations, "instructions", instructions, MAX_INSTRUCTIONS_LENGTH);
    if (!violations.isEmpty()) {
      throw new InvalidRecipeException(violations);
    }
  }

  /**
   * The rule for a number of Servings, shared by anything that accepts one (a Recipe, or a search
   * for Recipes by Servings).
   */
  public static Optional<Violation> servingsViolation(int servings) {
    if (servings < MIN_SERVINGS || servings > MAX_SERVINGS) {
      return Optional.of(
          new Violation(
              "servings", "must be between %d and %d".formatted(MIN_SERVINGS, MAX_SERVINGS)));
    }
    return Optional.empty();
  }

  private static void checkServings(List<Violation> violations, Integer servings) {
    if (servings == null) {
      violations.add(new Violation("servings", NOT_NULL));
    } else {
      servingsViolation(servings).ifPresent(violations::add);
    }
  }

  private static void checkIngredients(List<Violation> violations, List<Ingredient> ingredients) {
    if (ingredients.size() < MIN_INGREDIENTS || ingredients.size() > MAX_INGREDIENTS) {
      violations.add(
          new Violation(
              "ingredients",
              "must contain between %d and %d ingredients"
                  .formatted(MIN_INGREDIENTS, MAX_INGREDIENTS)));
    }
    var seenNames = new HashSet<String>();
    for (int i = 0; i < ingredients.size(); i++) {
      var ingredient = ingredients.get(i);
      var field = "ingredients[%d]".formatted(i);
      if (ingredient == null) {
        violations.add(new Violation(field, NOT_NULL));
        continue;
      }
      checkText(violations, field + ".name", ingredient.name(), MAX_INGREDIENT_NAME_LENGTH);
      var quantity = ingredient.quantity();
      if (quantity != null && quantity.length() > MAX_QUANTITY_LENGTH) {
        violations.add(new Violation(field + ".quantity", tooLong(MAX_QUANTITY_LENGTH)));
      }
      if (!Text.isBlank(ingredient.name())
          && !seenNames.add(ingredient.name().toLowerCase(Locale.ROOT))) {
        violations.add(new Violation(field + ".name", "duplicates another ingredient"));
      }
    }
  }

  private static void checkText(List<Violation> violations, String field, String value, int max) {
    if (Text.isBlank(value)) {
      violations.add(new Violation(field, "must not be blank"));
    } else if (value.length() > max) {
      violations.add(new Violation(field, tooLong(max)));
    }
  }

  private static String tooLong(int max) {
    return "must be at most %d characters".formatted(max);
  }
}

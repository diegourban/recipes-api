package com.diegourban.recipes.application;

import com.diegourban.recipes.domain.RecipeDetails;
import com.diegourban.recipes.domain.Violation;
import java.util.ArrayList;
import java.util.List;

/**
 * The Search criteria a Recipe must all satisfy; {@link #all()} matches every Recipe. A {@code
 * null} single-value criterion is not applied, and neither is an empty list of ingredient terms
 * (lists are never {@code null}). Text to search for is trimmed and must not be blank. Ingredient
 * terms are at most {@value #MAX_TERM_LENGTH} characters, the longest an Ingredient name can be,
 * with at most {@value #MAX_TERMS} per list. Instructions text is {@value
 * #MIN_INSTRUCTIONS_TEXT_LENGTH} to {@value #MAX_INSTRUCTIONS_TEXT_LENGTH} characters.
 *
 * @param vegetarian whether the Recipe must be Vegetarian ({@code true}) or not ({@code false})
 * @param servings the exact number of Servings the Recipe must be written for
 * @param includedIngredients terms that must each be part of one of the Recipe's Ingredient names,
 *     ignoring case
 * @param excludedIngredients terms that may not be part of any of the Recipe's Ingredient names,
 *     ignoring case
 * @param instructions text that must be part of the Recipe's Instructions, ignoring case
 */
public record RecipeSearchCriteria(
    Boolean vegetarian,
    Integer servings,
    List<String> includedIngredients,
    List<String> excludedIngredients,
    String instructions) {

  public static final int MAX_TERMS = 20;
  public static final int MAX_TERM_LENGTH = RecipeDetails.MAX_INGREDIENT_NAME_LENGTH;

  /** Shorter text matches almost every Recipe and can't use the trigram index. */
  public static final int MIN_INSTRUCTIONS_TEXT_LENGTH = 3;

  /** Searches are for a word or phrase, not a passage; this also keeps the URL short. */
  public static final int MAX_INSTRUCTIONS_TEXT_LENGTH = 200;

  private static final RecipeSearchCriteria ALL =
      new RecipeSearchCriteria(null, null, List.of(), List.of(), null);

  public RecipeSearchCriteria {
    includedIngredients = trimmed(includedIngredients);
    excludedIngredients = trimmed(excludedIngredients);
    instructions = instructions == null ? null : instructions.strip();
    var violations = new ArrayList<Violation>();
    if (servings != null) {
      RecipeDetails.servingsViolation(servings).ifPresent(violations::add);
    }
    checkTerms(violations, "includeIngredient", includedIngredients);
    checkTerms(violations, "excludeIngredient", excludedIngredients);
    if (instructions != null) {
      checkTerm(
          violations,
          "instructions",
          instructions,
          MIN_INSTRUCTIONS_TEXT_LENGTH,
          MAX_INSTRUCTIONS_TEXT_LENGTH);
    }
    if (!violations.isEmpty()) {
      throw new InvalidSearchRequestException(violations);
    }
  }

  /** No criteria: every Recipe matches. */
  public static RecipeSearchCriteria all() {
    return ALL;
  }

  public RecipeSearchCriteria withVegetarian(Boolean vegetarian) {
    return new RecipeSearchCriteria(
        vegetarian, servings, includedIngredients, excludedIngredients, instructions);
  }

  public RecipeSearchCriteria withServings(Integer servings) {
    return new RecipeSearchCriteria(
        vegetarian, servings, includedIngredients, excludedIngredients, instructions);
  }

  public RecipeSearchCriteria withIncludedIngredients(List<String> terms) {
    return new RecipeSearchCriteria(vegetarian, servings, terms, excludedIngredients, instructions);
  }

  public RecipeSearchCriteria withExcludedIngredients(List<String> terms) {
    return new RecipeSearchCriteria(vegetarian, servings, includedIngredients, terms, instructions);
  }

  public RecipeSearchCriteria withInstructions(String text) {
    return new RecipeSearchCriteria(
        vegetarian, servings, includedIngredients, excludedIngredients, text);
  }

  private static List<String> trimmed(List<String> terms) {
    return terms == null ? List.of() : terms.stream().map(t -> t == null ? "" : t.strip()).toList();
  }

  private static void checkTerms(List<Violation> violations, String field, List<String> terms) {
    if (terms.size() > MAX_TERMS) {
      violations.add(new Violation(field, "must have at most %d terms".formatted(MAX_TERMS)));
      return;
    }
    for (int i = 0; i < terms.size(); i++) {
      checkTerm(violations, "%s[%d]".formatted(field, i), terms.get(i), 1, MAX_TERM_LENGTH);
    }
  }

  private static void checkTerm(
      List<Violation> violations, String field, String term, int min, int max) {
    if (term.isEmpty()) {
      violations.add(new Violation(field, "must not be blank"));
    } else if (term.length() < min) {
      violations.add(new Violation(field, "must be at least %d characters".formatted(min)));
    } else if (term.length() > max) {
      violations.add(new Violation(field, "must be at most %d characters".formatted(max)));
    }
  }
}

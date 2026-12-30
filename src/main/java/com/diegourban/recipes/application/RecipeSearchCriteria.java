package com.diegourban.recipes.application;

import com.diegourban.recipes.domain.RecipeDetails;
import com.diegourban.recipes.domain.Violation;
import java.util.ArrayList;
import java.util.List;

/**
 * The Search criteria a Recipe must all satisfy; {@link #all()} matches every Recipe. A {@code
 * null} single-value criterion is not applied, and neither is an empty list of ingredient terms
 * (lists are never {@code null}). Ingredient terms are trimmed, non-blank, at most {@value
 * #MAX_TERM_LENGTH} characters, and at most {@value #MAX_TERMS} per list.
 *
 * @param vegetarian whether the Recipe must be Vegetarian ({@code true}) or not ({@code false})
 * @param servings the exact number of Servings the Recipe must be written for
 * @param includedIngredients terms that must each be part of one of the Recipe's Ingredient names,
 *     ignoring case
 * @param excludedIngredients terms that may not be part of any of the Recipe's Ingredient names,
 *     ignoring case
 */
public record RecipeSearchCriteria(
    Boolean vegetarian,
    Integer servings,
    List<String> includedIngredients,
    List<String> excludedIngredients) {

  public static final int MAX_TERMS = 20;
  public static final int MAX_TERM_LENGTH = RecipeDetails.MAX_INGREDIENT_NAME_LENGTH;

  private static final RecipeSearchCriteria ALL =
      new RecipeSearchCriteria(null, null, List.of(), List.of());

  public RecipeSearchCriteria {
    includedIngredients = trimmed(includedIngredients);
    excludedIngredients = trimmed(excludedIngredients);
    var violations = new ArrayList<Violation>();
    if (servings != null) {
      RecipeDetails.servingsViolation(servings).ifPresent(violations::add);
    }
    checkTerms(violations, "includeIngredient", includedIngredients);
    checkTerms(violations, "excludeIngredient", excludedIngredients);
    if (!violations.isEmpty()) {
      throw new InvalidSearchRequestException(violations);
    }
  }

  /** No criteria: every Recipe matches. */
  public static RecipeSearchCriteria all() {
    return ALL;
  }

  public RecipeSearchCriteria withVegetarian(Boolean vegetarian) {
    return new RecipeSearchCriteria(vegetarian, servings, includedIngredients, excludedIngredients);
  }

  public RecipeSearchCriteria withServings(Integer servings) {
    return new RecipeSearchCriteria(vegetarian, servings, includedIngredients, excludedIngredients);
  }

  public RecipeSearchCriteria withIncludedIngredients(List<String> terms) {
    return new RecipeSearchCriteria(vegetarian, servings, terms, excludedIngredients);
  }

  public RecipeSearchCriteria withExcludedIngredients(List<String> terms) {
    return new RecipeSearchCriteria(vegetarian, servings, includedIngredients, terms);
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
      var term = terms.get(i);
      var termField = "%s[%d]".formatted(field, i);
      if (term.isEmpty()) {
        violations.add(new Violation(termField, "must not be blank"));
      } else if (term.length() > MAX_TERM_LENGTH) {
        violations.add(
            new Violation(termField, "must be at most %d characters".formatted(MAX_TERM_LENGTH)));
      }
    }
  }
}

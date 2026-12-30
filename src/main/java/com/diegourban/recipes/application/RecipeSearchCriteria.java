package com.diegourban.recipes.application;

import com.diegourban.recipes.domain.RecipeDetails;
import java.util.List;

/**
 * The Search criteria a Recipe must all satisfy. A {@code null} criterion is not applied, so {@link
 * #all()} matches every Recipe.
 *
 * @param vegetarian whether the Recipe must be Vegetarian ({@code true}) or not ({@code false})
 * @param servings the exact number of Servings the Recipe must be written for
 */
public record RecipeSearchCriteria(Boolean vegetarian, Integer servings) {

  private static final RecipeSearchCriteria ALL = new RecipeSearchCriteria(null, null);

  public RecipeSearchCriteria {
    if (servings != null) {
      RecipeDetails.servingsViolation(servings)
          .ifPresent(violation -> {
            throw new InvalidSearchRequestException(List.of(violation));
          });
    }
  }

  /** No criteria: every Recipe matches. */
  public static RecipeSearchCriteria all() {
    return ALL;
  }

  public RecipeSearchCriteria withVegetarian(Boolean vegetarian) {
    return new RecipeSearchCriteria(vegetarian, servings);
  }

  public RecipeSearchCriteria withServings(Integer servings) {
    return new RecipeSearchCriteria(vegetarian, servings);
  }
}

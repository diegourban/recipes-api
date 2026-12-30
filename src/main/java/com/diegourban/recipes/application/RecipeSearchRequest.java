package com.diegourban.recipes.application;

import com.diegourban.recipes.domain.Violation;
import java.util.ArrayList;
import java.util.List;

/** A search as a client asks for it: the Search criteria and the page wanted. */
public record RecipeSearchRequest(RecipeSearchCriteria criteria, PageRequest page) {

  /**
   * Builds the request from raw input, checking criteria and paging together so every invalid
   * parameter is reported at once.
   *
   * @throws InvalidSearchRequestException listing every violation
   */
  public static RecipeSearchRequest of(
      Boolean vegetarian,
      Integer servings,
      List<String> includedIngredients,
      List<String> excludedIngredients,
      String instructions,
      int page,
      int size) {
    var violations = new ArrayList<Violation>();
    RecipeSearchCriteria criteria = null;
    PageRequest pageRequest = null;
    try {
      criteria =
          new RecipeSearchCriteria(
              vegetarian, servings, includedIngredients, excludedIngredients, instructions);
    } catch (InvalidSearchRequestException e) {
      violations.addAll(e.violations());
    }
    try {
      pageRequest = new PageRequest(page, size);
    } catch (InvalidSearchRequestException e) {
      violations.addAll(e.violations());
    }
    if (!violations.isEmpty()) {
      throw new InvalidSearchRequestException(violations);
    }
    return new RecipeSearchRequest(criteria, pageRequest);
  }
}

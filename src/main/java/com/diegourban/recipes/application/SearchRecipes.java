package com.diegourban.recipes.application;

import com.diegourban.recipes.domain.Recipe;

/**
 * Finds the Recipes matching the Search criteria, one page at a time, sorted by name ignoring case
 * and then by id.
 */
public class SearchRecipes {

  private final RecipeRepository recipes;

  public SearchRecipes(RecipeRepository recipes) {
    this.recipes = recipes;
  }

  public Page<Recipe> search(RecipeSearchCriteria criteria, PageRequest pageRequest) {
    return recipes.search(criteria, pageRequest);
  }
}

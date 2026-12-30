package com.diegourban.recipes.application;

import com.diegourban.recipes.domain.Recipe;
import com.diegourban.recipes.domain.RecipeId;

/** Fetches one Recipe by id. */
public class GetRecipe {

  private final RecipeRepository recipes;

  public GetRecipe(RecipeRepository recipes) {
    this.recipes = recipes;
  }

  /**
   * @throws RecipeNotFoundException if no Recipe has this id
   */
  public Recipe get(RecipeId id) {
    return recipes.findById(id).orElseThrow(() -> new RecipeNotFoundException(id));
  }
}

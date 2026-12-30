package com.diegourban.recipes.application;

import com.diegourban.recipes.domain.RecipeId;

/** Permanently removes a Recipe, with its Ingredients, from the collection. */
public class DeleteRecipe {

  private final RecipeRepository recipes;

  public DeleteRecipe(RecipeRepository recipes) {
    this.recipes = recipes;
  }

  /**
   * @throws RecipeNotFoundException if no Recipe has this id
   * @throws StaleRecipeException if the Recipe is not at an expected version
   */
  public void delete(RecipeId id, VersionPrecondition precondition) {
    if (!recipes.remove(id, precondition)) {
      throw new RecipeNotFoundException(id);
    }
  }
}

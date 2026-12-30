package com.diegourban.recipes.application;

import com.diegourban.recipes.domain.Recipe;
import com.diegourban.recipes.domain.RecipeDetails;
import com.diegourban.recipes.domain.RecipeId;
import java.time.Clock;

/** Replaces everything about a Recipe its author provides. */
public class UpdateRecipe {

  private final RecipeRepository recipes;
  private final Clock clock;

  public UpdateRecipe(RecipeRepository recipes, Clock clock) {
    this.recipes = recipes;
    this.clock = clock;
  }

  /**
   * Checks run in this order: the Recipe exists, the precondition holds, the new name is free.
   *
   * @throws RecipeNotFoundException if no Recipe has this id
   * @throws StaleRecipeException if the Recipe is not at an expected version, now or when saving
   * @throws DuplicateRecipeNameException if another Recipe already has the new name
   */
  public Recipe update(RecipeId id, RecipeDetails details, VersionPrecondition precondition) {
    var current = recipes.findById(id).orElseThrow(() -> new RecipeNotFoundException(id));
    if (!precondition.isSatisfiedBy(current.version())) {
      throw new StaleRecipeException(id);
    }
    if (!current.isNamed(details.name()) && recipes.existsWithName(details.name())) {
      throw new DuplicateRecipeNameException(details.name());
    }
    return recipes.update(current.replace(details, clock));
  }
}

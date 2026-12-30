package com.diegourban.recipes.application;

import com.diegourban.recipes.domain.Recipe;
import com.diegourban.recipes.domain.RecipeDetails;
import java.time.Clock;

/** Adds a Recipe to the collection. Its name must not already be taken, ignoring case. */
public class CreateRecipe {

  private final RecipeRepository recipes;
  private final Clock clock;

  public CreateRecipe(RecipeRepository recipes, Clock clock) {
    this.recipes = recipes;
    this.clock = clock;
  }

  /**
   * @throws DuplicateRecipeNameException if another Recipe already has this name
   */
  public Recipe create(RecipeDetails details) {
    if (recipes.existsWithName(details.name())) {
      throw new DuplicateRecipeNameException(details.name());
    }
    return recipes.add(Recipe.create(details, clock));
  }
}

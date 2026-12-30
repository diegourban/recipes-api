package com.diegourban.recipes.application;

import com.diegourban.recipes.domain.Recipe;
import com.diegourban.recipes.domain.RecipeDetails;
import java.time.Clock;

/** Adds a Recipe to the collection. */
public class CreateRecipe {

  private final RecipeRepository recipes;
  private final Clock clock;

  public CreateRecipe(RecipeRepository recipes, Clock clock) {
    this.recipes = recipes;
    this.clock = clock;
  }

  public Recipe create(RecipeDetails details) {
    return recipes.add(Recipe.create(details, clock));
  }
}

package com.diegourban.recipes.application;

import com.diegourban.recipes.domain.Recipe;
import com.diegourban.recipes.domain.RecipeId;
import java.util.Optional;

/** Port to wherever Recipes are stored. Each call is atomic. */
public interface RecipeRepository {

  /** Stores a new Recipe and returns it as stored, with its current version. */
  Recipe add(Recipe recipe);

  Optional<Recipe> findById(RecipeId id);
}

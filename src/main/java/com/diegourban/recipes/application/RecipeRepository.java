package com.diegourban.recipes.application;

import com.diegourban.recipes.domain.Recipe;
import com.diegourban.recipes.domain.RecipeId;
import java.util.Optional;

/** Port to wherever Recipes are stored. Each call is atomic. */
public interface RecipeRepository {

  /**
   * Stores a new Recipe and returns it as stored, with its current version.
   *
   * @throws DuplicateRecipeNameException if another Recipe already has its name, ignoring case
   */
  Recipe add(Recipe recipe);

  /** Whether any Recipe has this name, ignoring case. */
  boolean existsWithName(String name);

  Optional<Recipe> findById(RecipeId id);

  /**
   * Removes the Recipe and its Ingredients.
   *
   * @return whether a Recipe with this id existed
   */
  boolean remove(RecipeId id);
}

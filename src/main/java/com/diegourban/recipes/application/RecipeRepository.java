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

  /**
   * Stores a changed Recipe, provided the stored one is still at {@code recipe.version()}, and
   * returns it as stored, with its next version.
   *
   * @throws RecipeNotFoundException if no Recipe has its id
   * @throws StaleRecipeException if the stored Recipe is at another version
   * @throws DuplicateRecipeNameException if another Recipe already has its name, ignoring case
   */
  Recipe update(Recipe recipe);

  Optional<Recipe> findById(RecipeId id);

  /**
   * The Recipes matching every criterion, sorted by name ignoring case and then by id, read from a
   * single consistent snapshot.
   */
  Page<Recipe> search(RecipeSearchCriteria criteria, PageRequest pageRequest);

  /**
   * Removes the Recipe and its Ingredients, provided it satisfies the precondition.
   *
   * @return whether a Recipe with this id existed
   * @throws StaleRecipeException if the Recipe exists but is not at an expected version
   */
  boolean remove(RecipeId id, VersionPrecondition precondition);
}

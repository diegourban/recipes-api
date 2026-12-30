package com.diegourban.recipes.application;

import com.diegourban.recipes.domain.Recipe;
import com.diegourban.recipes.domain.RecipeId;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Fake {@link RecipeRepository} for use-case tests: behaves like the real one, minus the database.
 */
class InMemoryRecipeRepository implements RecipeRepository {

  private final Map<RecipeId, Recipe> recipes = new LinkedHashMap<>();

  @Override
  public Recipe add(Recipe recipe) {
    recipes.put(recipe.id(), recipe);
    return recipe;
  }

  @Override
  public Optional<Recipe> findById(RecipeId id) {
    return Optional.ofNullable(recipes.get(id));
  }
}

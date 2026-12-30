package com.diegourban.recipes.application;

import com.diegourban.recipes.domain.Recipe;
import com.diegourban.recipes.domain.RecipeId;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Fake {@link RecipeRepository} for use-case tests: behaves like the real one, minus the database.
 */
class InMemoryRecipeRepository implements RecipeRepository {

  private final Map<RecipeId, Recipe> recipes = new LinkedHashMap<>();

  @Override
  public Recipe add(Recipe recipe) {
    if (existsWithName(recipe.details().name())) {
      throw new DuplicateRecipeNameException(recipe.details().name());
    }
    recipes.put(recipe.id(), recipe);
    return recipe;
  }

  @Override
  public boolean existsWithName(String name) {
    return recipes.values().stream()
        .anyMatch(r -> lowerCase(r.details().name()).equals(lowerCase(name)));
  }

  /** Same folding as PostgreSQL's {@code lower()}, which the real adapter relies on. */
  private static String lowerCase(String name) {
    return name.toLowerCase(Locale.ROOT);
  }

  @Override
  public Optional<Recipe> findById(RecipeId id) {
    return Optional.ofNullable(recipes.get(id));
  }

  @Override
  public boolean remove(RecipeId id) {
    return recipes.remove(id) != null;
  }
}

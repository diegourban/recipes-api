package com.diegourban.recipes.application;

import com.diegourban.recipes.domain.Recipe;
import com.diegourban.recipes.domain.RecipeId;
import java.util.Comparator;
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
  public Recipe update(Recipe recipe) {
    var stored = recipes.get(recipe.id());
    if (stored == null) {
      throw new RecipeNotFoundException(recipe.id());
    }
    if (stored.version() != recipe.version()) {
      throw new StaleRecipeException(recipe.id());
    }
    var nameTakenByAnother =
        recipes.values().stream()
            .anyMatch(r -> !r.id().equals(recipe.id()) && r.isNamed(recipe.details().name()));
    if (nameTakenByAnother) {
      throw new DuplicateRecipeNameException(recipe.details().name());
    }
    var next =
        new Recipe(
            recipe.id(),
            recipe.details(),
            recipe.createdAt(),
            recipe.updatedAt(),
            recipe.version() + 1);
    recipes.put(next.id(), next);
    return next;
  }

  @Override
  public boolean existsWithName(String name) {
    return recipes.values().stream().anyMatch(r -> r.isNamed(name));
  }

  @Override
  public Optional<Recipe> findById(RecipeId id) {
    return Optional.ofNullable(recipes.get(id));
  }

  @Override
  public Page<Recipe> search(RecipeSearchCriteria criteria, PageRequest pageRequest) {
    var sorted =
        recipes.values().stream()
            .filter(r -> matches(r, criteria))
            .sorted(
                Comparator.comparing((Recipe r) -> r.details().name().toLowerCase(Locale.ROOT))
                    .thenComparing(r -> r.id().value()))
            .toList();
    var content = sorted.stream().skip(pageRequest.offset()).limit(pageRequest.size()).toList();
    return new Page<>(content, pageRequest, sorted.size());
  }

  private static boolean matches(Recipe recipe, RecipeSearchCriteria criteria) {
    var details = recipe.details();
    return (criteria.vegetarian() == null || details.vegetarian() == criteria.vegetarian())
        && (criteria.servings() == null || details.servings() == criteria.servings())
        && criteria.includedIngredients().stream().allMatch(term -> hasIngredient(recipe, term))
        && criteria.excludedIngredients().stream().noneMatch(term -> hasIngredient(recipe, term))
        && (criteria.instructions() == null
            || details
                .instructions()
                .toLowerCase(Locale.ROOT)
                .contains(criteria.instructions().toLowerCase(Locale.ROOT)));
  }

  private static boolean hasIngredient(Recipe recipe, String term) {
    var lowerTerm = term.toLowerCase(Locale.ROOT);
    return recipe.details().ingredients().stream()
        .anyMatch(i -> i.name().toLowerCase(Locale.ROOT).contains(lowerTerm));
  }

  @Override
  public boolean remove(RecipeId id, VersionPrecondition precondition) {
    var stored = recipes.get(id);
    if (stored == null) {
      return false;
    }
    if (!precondition.isSatisfiedBy(stored.version())) {
      throw new StaleRecipeException(id);
    }
    recipes.remove(id);
    return true;
  }
}

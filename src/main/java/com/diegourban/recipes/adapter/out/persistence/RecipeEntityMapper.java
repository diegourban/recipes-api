package com.diegourban.recipes.adapter.out.persistence;

import com.diegourban.recipes.domain.Ingredient;
import com.diegourban.recipes.domain.Recipe;
import com.diegourban.recipes.domain.RecipeDetails;
import com.diegourban.recipes.domain.RecipeId;

/** Maps between the domain Recipe and its persistence model (ADR 0005). */
final class RecipeEntityMapper {

  private RecipeEntityMapper() {}

  static void copyInto(RecipeEntity entity, Recipe recipe) {
    var details = recipe.details();
    entity.setDetails(
        details.name(),
        details.vegetarian(),
        details.servings(),
        details.ingredients().stream()
            .map(i -> new IngredientEmbeddable(i.name(), i.quantity()))
            .toList(),
        details.instructions());
    entity.setTimestamps(recipe.createdAt(), recipe.updatedAt());
  }

  static Recipe toDomain(RecipeEntity entity) {
    var details =
        new RecipeDetails(
            entity.name(),
            entity.vegetarian(),
            entity.servings(),
            entity.ingredients().stream().map(i -> new Ingredient(i.name(), i.quantity())).toList(),
            entity.instructions());
    return new Recipe(
        new RecipeId(entity.publicId()),
        details,
        entity.createdAt(),
        entity.updatedAt(),
        entity.version());
  }
}

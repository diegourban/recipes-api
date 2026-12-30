package com.diegourban.recipes.adapter.in.web;

import com.diegourban.recipes.adapter.in.web.model.IngredientDto;
import com.diegourban.recipes.adapter.in.web.model.RecipeDto;
import com.diegourban.recipes.adapter.in.web.model.RecipePageDto;
import com.diegourban.recipes.adapter.in.web.model.RecipeRequestDto;
import com.diegourban.recipes.application.Page;
import com.diegourban.recipes.domain.Ingredient;
import com.diegourban.recipes.domain.Recipe;
import com.diegourban.recipes.domain.RecipeDetails;
import java.time.ZoneOffset;

/** Maps between the generated API models and the domain. */
final class RecipeWebMapper {

  private RecipeWebMapper() {}

  /**
   * @throws com.diegourban.recipes.domain.InvalidRecipeException if the request breaks a domain
   *     rule
   */
  static RecipeDetails toDetails(RecipeRequestDto request) {
    var ingredients = request.getIngredients();
    return RecipeDetails.of(
        request.getName(),
        request.getVegetarian(),
        request.getServings(),
        ingredients == null
            ? null
            : ingredients.stream().map(RecipeWebMapper::toIngredient).toList(),
        request.getInstructions());
  }

  private static Ingredient toIngredient(IngredientDto dto) {
    return dto == null ? null : new Ingredient(dto.getName(), dto.getQuantity());
  }

  static RecipeDto toDto(Recipe recipe) {
    var details = recipe.details();
    return new RecipeDto()
        .id(recipe.id().value())
        .name(details.name())
        .vegetarian(details.vegetarian())
        .servings(details.servings())
        .ingredients(
            details.ingredients().stream()
                .map(i -> new IngredientDto(i.name()).quantity(i.quantity()))
                .toList())
        .instructions(details.instructions())
        .createdAt(recipe.createdAt().atOffset(ZoneOffset.UTC))
        .updatedAt(recipe.updatedAt().atOffset(ZoneOffset.UTC));
  }

  static RecipePageDto toDto(Page<Recipe> page) {
    return new RecipePageDto()
        .content(page.content().stream().map(RecipeWebMapper::toDto).toList())
        .page(page.page())
        .size(page.size())
        .totalElements(page.totalElements())
        .totalPages(page.totalPages());
  }

  /** Strong ETag for the Recipe's current version. */
  static String etag(Recipe recipe) {
    return "\"" + recipe.version() + "\"";
  }
}

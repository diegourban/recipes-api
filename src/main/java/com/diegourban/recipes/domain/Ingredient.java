package com.diegourban.recipes.domain;

/**
 * Something a Recipe is made with: a name and an optional free-text quantity. Text is trimmed, and
 * a blank quantity means none. Limits are enforced by {@link RecipeDetails}, the aggregate that
 * owns Ingredients.
 */
public record Ingredient(String name, String quantity) {

  public Ingredient {
    name = Text.trim(name);
    quantity = Text.trimToNull(quantity);
  }
}

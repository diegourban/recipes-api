package com.diegourban.recipes.application;

import com.diegourban.recipes.domain.RecipeId;

public class RecipeNotFoundException extends RuntimeException {

  public RecipeNotFoundException(RecipeId id) {
    super("No recipe with id " + id);
  }
}

package com.diegourban.recipes.application;

import com.diegourban.recipes.domain.RecipeId;

/** The Recipe changed since the version the client expected. */
public class StaleRecipeException extends RuntimeException {

  public StaleRecipeException(RecipeId id) {
    super(
        "Recipe %s has changed since it was last fetched; fetch it again and retry".formatted(id));
  }
}

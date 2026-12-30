package com.diegourban.recipes.domain;

import java.util.Objects;
import java.util.UUID;

/** A Recipe's identity: the only identifier used outside the database (see ADR 0006). */
public record RecipeId(UUID value) {

  public RecipeId {
    Objects.requireNonNull(value, "value");
  }

  public static RecipeId generate() {
    return new RecipeId(UUID.randomUUID());
  }

  @Override
  public String toString() {
    return value.toString();
  }
}

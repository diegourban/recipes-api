package com.diegourban.recipes.domain;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;

/**
 * A Recipe in the collection. {@code version} increases with every change and backs optimistic
 * locking; it is opaque to clients.
 */
public record Recipe(
    RecipeId id, RecipeDetails details, Instant createdAt, Instant updatedAt, long version) {

  public Recipe {
    Objects.requireNonNull(id, "id");
    Objects.requireNonNull(details, "details");
    Objects.requireNonNull(createdAt, "createdAt");
    Objects.requireNonNull(updatedAt, "updatedAt");
  }

  public static Recipe create(RecipeDetails details, Clock clock) {
    var now = clock.instant();
    return new Recipe(RecipeId.generate(), details, now, now, 0);
  }
}

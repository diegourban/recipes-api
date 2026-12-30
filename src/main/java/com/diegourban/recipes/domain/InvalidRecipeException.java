package com.diegourban.recipes.domain;

import java.util.List;

/** Recipe details that break one or more domain rules. Carries every violation found. */
public class InvalidRecipeException extends RuntimeException {

  private final List<Violation> violations;

  public InvalidRecipeException(List<Violation> violations) {
    super("Invalid recipe: " + violations);
    this.violations = List.copyOf(violations);
  }

  public List<Violation> violations() {
    return violations;
  }
}

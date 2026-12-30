package com.diegourban.recipes.application;

import com.diegourban.recipes.domain.Violation;
import java.util.List;

/** A page number or size outside the allowed range. Carries every violation found. */
public class InvalidPageRequestException extends RuntimeException {

  private final List<Violation> violations;

  public InvalidPageRequestException(List<Violation> violations) {
    super("Invalid page request: " + violations);
    this.violations = List.copyOf(violations);
  }

  public List<Violation> violations() {
    return violations;
  }
}

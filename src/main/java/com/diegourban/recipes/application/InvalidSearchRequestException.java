package com.diegourban.recipes.application;

import com.diegourban.recipes.domain.Violation;
import java.util.List;

/** Search criteria or paging outside the allowed ranges. Carries every violation found. */
public class InvalidSearchRequestException extends RuntimeException {

  private final List<Violation> violations;

  public InvalidSearchRequestException(List<Violation> violations) {
    super("Invalid search request: " + violations);
    this.violations = List.copyOf(violations);
  }

  public List<Violation> violations() {
    return violations;
  }
}

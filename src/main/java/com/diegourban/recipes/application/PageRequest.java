package com.diegourban.recipes.application;

import com.diegourban.recipes.domain.Violation;
import java.util.ArrayList;

/** Which page of results to return: zero-based {@code page}, and {@code size} from 1 to 100. */
public record PageRequest(int page, int size) {

  public static final int MAX_SIZE = 100;

  public PageRequest {
    var violations = new ArrayList<Violation>();
    if (page < 0) {
      violations.add(new Violation("page", "must be 0 or more"));
    }
    if (size < 1 || size > MAX_SIZE) {
      violations.add(new Violation("size", "must be between 1 and %d".formatted(MAX_SIZE)));
    }
    if (!violations.isEmpty()) {
      throw new InvalidSearchRequestException(violations);
    }
  }

  /** Index of the first result on this page. */
  public long offset() {
    return (long) page * size;
  }
}

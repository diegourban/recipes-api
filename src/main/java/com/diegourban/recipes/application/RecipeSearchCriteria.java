package com.diegourban.recipes.application;

/**
 * The Search criteria a Recipe must all satisfy. None yet, so every Recipe matches; criteria are
 * added one ticket at a time.
 */
public record RecipeSearchCriteria() {

  private static final RecipeSearchCriteria ALL = new RecipeSearchCriteria();

  /** No criteria: every Recipe matches. */
  public static RecipeSearchCriteria all() {
    return ALL;
  }
}

package com.diegourban.recipes.application;

/** Another Recipe in the collection already has this name, ignoring case. */
public class DuplicateRecipeNameException extends RuntimeException {

  public DuplicateRecipeNameException(String name) {
    super("A recipe named '%s' already exists".formatted(name));
  }
}

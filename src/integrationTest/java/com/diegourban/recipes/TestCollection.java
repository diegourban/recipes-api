package com.diegourban.recipes;

import org.springframework.jdbc.core.simple.JdbcClient;

/** Test support for starting from a known collection of Recipes. */
final class TestCollection {

  private TestCollection() {}

  /**
   * Removes every Recipe (Ingredients go with them through the foreign key's cascade). Tests that
   * assert on whole result sets call this first; others use unique names and don't need to.
   */
  static void empty(JdbcClient jdbc) {
    jdbc.sql("delete from recipe").update();
  }
}

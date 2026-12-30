package com.diegourban.recipes.domain;

final class Text {

  private Text() {}

  static String trim(String value) {
    return value == null ? null : value.strip();
  }

  static String trimToNull(String value) {
    var trimmed = trim(value);
    return trimmed == null || trimmed.isEmpty() ? null : trimmed;
  }

  static boolean isBlank(String value) {
    return value == null || value.isBlank();
  }
}

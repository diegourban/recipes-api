package com.diegourban.recipes.adapter.in.web;

import com.diegourban.recipes.application.VersionPrecondition;
import java.util.ArrayList;
import java.util.regex.Pattern;

/**
 * Reads an {@code If-Match} header into a {@link VersionPrecondition}. ETags are strong and quoted
 * versions, compared character for character as RFC 9110 requires, so {@code "03"} does not match
 * {@code "3"}. {@code *} or no header means no expectation; weak or malformed tags can never match,
 * so they lead to 412, as RFC 9110 requires.
 */
final class IfMatch {

  /** Exactly how {@link RecipeWebMapper#etag} writes a version: no sign, no leading zeros. */
  private static final Pattern STRONG_VERSION_TAG = Pattern.compile("\"(0|[1-9]\\d{0,17})\"");

  private IfMatch() {}

  static VersionPrecondition parse(String header) {
    if (header == null || header.isBlank() || header.strip().equals("*")) {
      return VersionPrecondition.none();
    }
    var versions = new ArrayList<Long>();
    for (var tag : header.split(",")) {
      var matcher = STRONG_VERSION_TAG.matcher(tag.strip());
      if (matcher.matches()) {
        versions.add(Long.parseLong(matcher.group(1)));
      }
    }
    return VersionPrecondition.anyOf(versions);
  }
}

package com.diegourban.recipes.domain;

/** One broken rule: the offending field (for example {@code ingredients[2].name}) and why. */
public record Violation(String field, String message) {}

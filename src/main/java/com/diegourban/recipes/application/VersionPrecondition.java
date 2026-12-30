package com.diegourban.recipes.application;

import java.util.Collection;
import java.util.Set;

/**
 * The versions a client expects a Recipe to be at before changing it, from an {@code If-Match}
 * header. {@link #none()} means no expectation; an empty set of versions can never be satisfied.
 */
public final class VersionPrecondition {

  private static final VersionPrecondition NONE = new VersionPrecondition(true, Set.of());

  private final boolean unconditional;
  private final Set<Long> versions;

  private VersionPrecondition(boolean unconditional, Set<Long> versions) {
    this.unconditional = unconditional;
    this.versions = versions;
  }

  public static VersionPrecondition none() {
    return NONE;
  }

  public static VersionPrecondition anyOf(Collection<Long> versions) {
    return new VersionPrecondition(false, Set.copyOf(versions));
  }

  public boolean isUnconditional() {
    return unconditional;
  }

  /** The acceptable versions; meaningful only when not {@link #isUnconditional()}. */
  public Set<Long> versions() {
    return versions;
  }

  public boolean isSatisfiedBy(long version) {
    return unconditional || versions.contains(version);
  }
}

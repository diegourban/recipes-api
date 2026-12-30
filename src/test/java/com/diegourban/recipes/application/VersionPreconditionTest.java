package com.diegourban.recipes.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class VersionPreconditionTest {

  @Test
  void noPreconditionIsSatisfiedByAnyVersion() {
    assertThat(VersionPrecondition.none().isSatisfiedBy(7)).isTrue();
  }

  @Test
  void aListOfVersionsIsSatisfiedOnlyByOneOfThem() {
    var precondition = VersionPrecondition.anyOf(List.of(3L, 4L));

    assertThat(precondition.isSatisfiedBy(4)).isTrue();
    assertThat(precondition.isSatisfiedBy(5)).isFalse();
  }

  @Test
  void anEmptyListCanNeverBeSatisfied() {
    assertThat(VersionPrecondition.anyOf(List.of()).isSatisfiedBy(0)).isFalse();
  }
}

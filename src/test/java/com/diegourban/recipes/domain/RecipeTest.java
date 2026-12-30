package com.diegourban.recipes.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;

class RecipeTest {

  private static final Instant NOW = Instant.parse("2026-12-30T10:15:30Z");
  private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);
  private static final RecipeDetails DETAILS =
      new RecipeDetails("Stew", false, 4, List.of(new Ingredient("beef", "1 kg")), "Simmer.");

  @Test
  void aNewRecipeIsStampedWithTheCurrentTimeAndStartsAtVersionZero() {
    var recipe = Recipe.create(DETAILS, CLOCK);

    assertThat(recipe.id()).isNotNull();
    assertThat(recipe.details()).isEqualTo(DETAILS);
    assertThat(recipe.createdAt()).isEqualTo(NOW);
    assertThat(recipe.updatedAt()).isEqualTo(NOW);
    assertThat(recipe.version()).isZero();
  }

  @Test
  void replacingKeepsIdentityCreationTimeAndVersionButStampsTheUpdateTime() {
    var later = Clock.fixed(NOW.plusSeconds(60), ZoneOffset.UTC);
    var recipe = Recipe.create(DETAILS, CLOCK);
    var soup = new RecipeDetails("Soup", true, 2, List.of(new Ingredient("leek", null)), "Blend.");

    var replaced = recipe.replace(soup, later);

    assertThat(replaced.id()).isEqualTo(recipe.id());
    assertThat(replaced.details()).isEqualTo(soup);
    assertThat(replaced.createdAt()).isEqualTo(NOW);
    assertThat(replaced.updatedAt()).isEqualTo(NOW.plusSeconds(60));
    assertThat(replaced.version()).isEqualTo(recipe.version());
  }

  @Test
  void aRecipeIsNamedByItsNameIgnoringCase() {
    var recipe = Recipe.create(DETAILS, CLOCK);

    assertThat(recipe.isNamed("sTEW")).isTrue();
    assertThat(recipe.isNamed("Stews")).isFalse();
  }

  @Test
  void eachNewRecipeGetsItsOwnId() {
    assertThat(Recipe.create(DETAILS, CLOCK).id()).isNotEqualTo(Recipe.create(DETAILS, CLOCK).id());
  }
}

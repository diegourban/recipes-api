package com.diegourban.recipes.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.diegourban.recipes.domain.Ingredient;
import com.diegourban.recipes.domain.RecipeDetails;
import com.diegourban.recipes.domain.Violation;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;

class SearchRecipesTest {

  private final RecipeRepository repository = new InMemoryRecipeRepository();
  private final CreateRecipe createRecipe =
      new CreateRecipe(
          repository, Clock.fixed(Instant.parse("2026-12-30T10:00:00Z"), ZoneOffset.UTC));
  private final SearchRecipes searchRecipes = new SearchRecipes(repository);

  @Test
  void anEmptyCollectionGivesAnEmptyPage() {
    var page = searchRecipes.search(RecipeSearchCriteria.all(), new PageRequest(0, 20));

    assertThat(page.content()).isEmpty();
    assertThat(page.totalElements()).isZero();
    assertThat(page.totalPages()).isZero();
  }

  @Test
  void recipesComeSortedByNameIgnoringCaseOnePageAtATime() {
    for (var name : List.of("banana bread", "Apple pie", "carrot cake", "Date loaf", "eclair")) {
      add(name);
    }

    var first = searchRecipes.search(RecipeSearchCriteria.all(), new PageRequest(0, 2));
    var last = searchRecipes.search(RecipeSearchCriteria.all(), new PageRequest(2, 2));

    assertThat(first.content())
        .extracting(r -> r.details().name())
        .containsExactly("Apple pie", "banana bread");
    assertThat(last.content()).extracting(r -> r.details().name()).containsExactly("eclair");
    assertThat(first.totalElements()).isEqualTo(5);
    assertThat(first.totalPages()).isEqualTo(3);
    assertThat(last.page()).isEqualTo(2);
    assertThat(last.size()).isEqualTo(2);
  }

  @Test
  void aPageBeyondTheLastIsEmpty() {
    add("Apple pie");

    var page = searchRecipes.search(RecipeSearchCriteria.all(), new PageRequest(5, 20));

    assertThat(page.content()).isEmpty();
    assertThat(page.totalElements()).isEqualTo(1);
  }

  @Test
  void pageNumbersStartAtZeroAndSizesRunFromOneToOneHundred() {
    assertThatThrownBy(() -> new PageRequest(-1, 0))
        .isInstanceOfSatisfying(
            InvalidPageRequestException.class,
            e ->
                assertThat(e.violations())
                    .extracting(Violation::field)
                    .containsExactly("page", "size"));
    assertThatThrownBy(() -> new PageRequest(0, 101))
        .isInstanceOf(InvalidPageRequestException.class);
    assertThat(new PageRequest(0, 100).size()).isEqualTo(100);
  }

  private void add(String name) {
    createRecipe.create(
        new RecipeDetails(name, true, 4, List.of(new Ingredient("flour", null)), "Bake."));
  }
}

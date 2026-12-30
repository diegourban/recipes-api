package com.diegourban.recipes.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.diegourban.recipes.domain.Ingredient;
import com.diegourban.recipes.domain.RecipeDetails;
import com.diegourban.recipes.domain.Violation;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;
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
  void vegetarianRecipesCanBeSearchedForOrLeftOut() {
    add("Lentil soup", true, 4);
    add("Beef stew", false, 4);

    assertThat(names(RecipeSearchCriteria.all().withVegetarian(true)))
        .containsExactly("Lentil soup");
    assertThat(names(RecipeSearchCriteria.all().withVegetarian(false)))
        .containsExactly("Beef stew");
  }

  @Test
  void servingsMatchExactly() {
    add("Dinner for two", true, 2);
    add("Family dinner", true, 4);
    add("Party platter", true, 8);

    assertThat(names(RecipeSearchCriteria.all().withServings(4))).containsExactly("Family dinner");
  }

  @Test
  void criteriaCombineWithAnd() {
    add("Vegetable curry", true, 4);
    add("Chicken curry", false, 4);
    add("Vegetable soup", true, 2);

    var criteria = RecipeSearchCriteria.all().withVegetarian(true).withServings(4);

    assertThat(names(criteria)).containsExactly("Vegetable curry");
  }

  @Test
  void criteriaStillComeSortedAndPaged() {
    add("c", true, 4);
    add("A", true, 4);
    add("b", false, 4);
    add("D", true, 4);

    var page =
        searchRecipes.search(
            RecipeSearchCriteria.all().withVegetarian(true), new PageRequest(1, 2));

    assertThat(page.content()).extracting(r -> r.details().name()).containsExactly("D");
    assertThat(page.totalElements()).isEqualTo(3);
  }

  @Test
  void anIncludedIngredientMatchesPartOfAnIngredientNameIgnoringCase() {
    add("Potato salad", "Baby Potatoes", "mayonnaise");
    add("Green salad", "lettuce");

    assertThat(names(RecipeSearchCriteria.all().withIncludedIngredients(List.of("potato"))))
        .containsExactly("Potato salad");
  }

  @Test
  void everyIncludedIngredientMustBePresent() {
    add("Potato leek soup", "potatoes", "leek");
    add("Mashed potatoes", "potatoes", "butter");

    assertThat(names(RecipeSearchCriteria.all().withIncludedIngredients(List.of("potato", "LEEK"))))
        .containsExactly("Potato leek soup");
  }

  @Test
  void noExcludedIngredientMayBePresent() {
    add("Salmon bake", "smoked salmon", "potatoes");
    add("Vegetable bake", "courgette", "potatoes");

    assertThat(names(RecipeSearchCriteria.all().withExcludedIngredients(List.of("salmon"))))
        .containsExactly("Vegetable bake");
  }

  @Test
  void includingAndExcludingTheSameIngredientMatchesNothing() {
    add("Salmon bake", "salmon");

    var criteria =
        RecipeSearchCriteria.all()
            .withIncludedIngredients(List.of("salmon"))
            .withExcludedIngredients(List.of("salmon"));

    assertThat(names(criteria)).isEmpty();
  }

  @Test
  void ingredientCriteriaCombineWithTheOthers() {
    add("Vegetable curry", true, 4, "potatoes");
    add("Chicken curry", false, 4, "potatoes");

    var criteria =
        RecipeSearchCriteria.all().withVegetarian(false).withIncludedIngredients(List.of("potato"));

    assertThat(names(criteria)).containsExactly("Chicken curry");
  }

  @Test
  void ingredientTermsAreTrimmedNonBlankAndLimited() {
    assertThat(
            RecipeSearchCriteria.all()
                .withIncludedIngredients(List.of(" leek "))
                .includedIngredients())
        .containsExactly("leek");

    var tooMany = IntStream.range(0, 21).mapToObj(i -> "term" + i).toList();
    assertThatThrownBy(() ->
            RecipeSearchCriteria.all()
                .withIncludedIngredients(List.of(" ", "x".repeat(101)))
                .withExcludedIngredients(tooMany))
        .isInstanceOf(InvalidSearchRequestException.class);
    assertThatThrownBy(
            () -> RecipeSearchCriteria.all().withIncludedIngredients(List.of(" ", "x".repeat(101))))
        .isInstanceOfSatisfying(
            InvalidSearchRequestException.class,
            e ->
                assertThat(e.violations())
                    .extracting(Violation::field)
                    .containsExactly("includeIngredient[0]", "includeIngredient[1]"));
  }

  @Test
  void eachIngredientListHoldsAtMostTwentyTerms() {
    var tooMany = IntStream.range(0, 21).mapToObj(i -> "term" + i).toList();

    assertThatThrownBy(() -> RecipeSearchCriteria.all().withExcludedIngredients(tooMany))
        .isInstanceOfSatisfying(
            InvalidSearchRequestException.class,
            e ->
                assertThat(e.violations())
                    .extracting(Violation::field)
                    .containsExactly("excludeIngredient"));
  }

  @Test
  void instructionsTextMatchesAnywhereIgnoringCase() {
    addWithInstructions("Roast potatoes", "Preheat the OVEN to 220C.");
    addWithInstructions("Gratin", "Use an ovenproof dish.");
    addWithInstructions("Salad", "Toss everything together.");

    assertThat(names(RecipeSearchCriteria.all().withInstructions("oven")))
        .containsExactly("Gratin", "Roast potatoes");
  }

  @Test
  void instructionsTextCombinesWithTheOtherCriteria() {
    addWithInstructions("Salmon bake", "Bake in the oven.");
    addWithInstructions("Vegetable bake", "Bake in the oven.");
    createRecipe.create(
        new RecipeDetails(
            "Fish pie", false, 4, List.of(new Ingredient("salmon", null)), "Bake in the oven."));

    var criteria =
        RecipeSearchCriteria.all()
            .withInstructions("oven")
            .withExcludedIngredients(List.of("salmon"));

    assertThat(names(criteria)).containsExactly("Salmon bake", "Vegetable bake");
  }

  @Test
  void instructionsTextRunsFromThreeToTwoHundredCharactersAfterTrimming() {
    assertThat(RecipeSearchCriteria.all().withInstructions(" ove ").instructions())
        .isEqualTo("ove");
    assertThat(RecipeSearchCriteria.all().withInstructions("i".repeat(200)).instructions())
        .hasSize(200);
    for (var text : List.of("ov", "  ov  ", "i".repeat(201))) {
      assertThatThrownBy(() -> RecipeSearchCriteria.all().withInstructions(text))
          .isInstanceOfSatisfying(
              InvalidSearchRequestException.class,
              e ->
                  assertThat(e.violations())
                      .extracting(Violation::field)
                      .containsExactly("instructions"));
    }
  }

  @Test
  void instructionsTextIsTrimmedAndMustNotBeBlank() {
    assertThat(RecipeSearchCriteria.all().withInstructions(" oven ").instructions())
        .isEqualTo("oven");
    assertThatThrownBy(() -> RecipeSearchCriteria.all().withInstructions("  "))
        .isInstanceOfSatisfying(
            InvalidSearchRequestException.class,
            e ->
                assertThat(e.violations())
                    .extracting(Violation::field)
                    .containsExactly("instructions"));
  }

  @Test
  void servingsToSearchForRunFromOneToOneHundred() {
    for (var servings : List.of(0, 101)) {
      assertThatThrownBy(() -> RecipeSearchCriteria.all().withServings(servings))
          .isInstanceOfSatisfying(
              InvalidSearchRequestException.class,
              e ->
                  assertThat(e.violations())
                      .extracting(Violation::field)
                      .containsExactly("servings"));
    }
  }

  @Test
  void invalidCriteriaAndPagingAreReportedTogether() {
    assertThatThrownBy(() -> RecipeSearchRequest.of(null, 0, List.of(), List.of(), null, -1, 500))
        .isInstanceOfSatisfying(
            InvalidSearchRequestException.class,
            e ->
                assertThat(e.violations())
                    .extracting(Violation::field)
                    .containsExactly("servings", "page", "size"));
  }

  @Test
  void aValidSearchRequestCarriesItsCriteriaAndPage() {
    var request = RecipeSearchRequest.of(true, 4, List.of("leek"), List.of(), "oven", 1, 10);

    assertThat(request.criteria().servings()).isEqualTo(4);
    assertThat(request.page()).isEqualTo(new PageRequest(1, 10));
  }

  @Test
  void pageNumbersStartAtZeroAndSizesRunFromOneToOneHundred() {
    assertThatThrownBy(() -> new PageRequest(-1, 0))
        .isInstanceOfSatisfying(
            InvalidSearchRequestException.class,
            e ->
                assertThat(e.violations())
                    .extracting(Violation::field)
                    .containsExactly("page", "size"));
    assertThatThrownBy(() -> new PageRequest(0, 101))
        .isInstanceOf(InvalidSearchRequestException.class);
    assertThat(new PageRequest(0, 100).size()).isEqualTo(100);
  }

  private void add(String name) {
    add(name, true, 4);
  }

  private void add(String name, boolean vegetarian, int servings) {
    add(name, vegetarian, servings, "flour");
  }

  private void add(String name, String... ingredients) {
    add(name, true, 4, ingredients);
  }

  private void add(String name, boolean vegetarian, int servings, String... ingredients) {
    createRecipe.create(
        new RecipeDetails(
            name,
            vegetarian,
            servings,
            Arrays.stream(ingredients).map(i -> new Ingredient(i, null)).toList(),
            "Bake."));
  }

  private void addWithInstructions(String name, String instructions) {
    createRecipe.create(
        new RecipeDetails(name, true, 4, List.of(new Ingredient("potatoes", null)), instructions));
  }

  private List<String> names(RecipeSearchCriteria criteria) {
    return searchRecipes.search(criteria, new PageRequest(0, 100)).content().stream()
        .map(r -> r.details().name())
        .toList();
  }
}

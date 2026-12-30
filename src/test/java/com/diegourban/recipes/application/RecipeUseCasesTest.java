package com.diegourban.recipes.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.diegourban.recipes.domain.Ingredient;
import com.diegourban.recipes.domain.RecipeDetails;
import com.diegourban.recipes.domain.RecipeId;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;

class RecipeUseCasesTest {

  private static final Instant NOW = Instant.parse("2026-12-30T10:15:30Z");
  private static final RecipeDetails STEW =
      new RecipeDetails("Stew", false, 4, List.of(new Ingredient("beef", "1 kg")), "Simmer.");

  private final RecipeRepository repository = new InMemoryRecipeRepository();
  private final CreateRecipe createRecipe =
      new CreateRecipe(repository, Clock.fixed(NOW, ZoneOffset.UTC));
  private final GetRecipe getRecipe = new GetRecipe(repository);
  private final DeleteRecipe deleteRecipe = new DeleteRecipe(repository);
  private final MutableClock clock = new MutableClock(NOW);
  private final UpdateRecipe updateRecipe = new UpdateRecipe(repository, clock);
  private static final RecipeDetails SOUP =
      new RecipeDetails(
          "Soup",
          true,
          2,
          List.of(new Ingredient("leek", null), new Ingredient("potatoes", "300 g")),
          "Blend.");

  @Test
  void anAddedRecipeCanBeFetchedById() {
    var created = createRecipe.create(STEW);

    var fetched = getRecipe.get(created.id());

    assertThat(fetched).isEqualTo(created);
    assertThat(fetched.details()).isEqualTo(STEW);
    assertThat(fetched.createdAt()).isEqualTo(NOW);
  }

  @Test
  void aRecipeCannotTakeANameAlreadyInTheCollectionIgnoringCaseAndSurroundingSpaces() {
    createRecipe.create(STEW);
    var sameNameDifferentCase =
        new RecipeDetails("  sTEW ", true, 2, List.of(new Ingredient("lentils", null)), "Simmer.");

    assertThatThrownBy(() -> createRecipe.create(sameNameDifferentCase))
        .isInstanceOf(DuplicateRecipeNameException.class)
        .hasMessageContaining("sTEW");
  }

  @Test
  void aRemovedRecipeIsGone() {
    var created = createRecipe.create(STEW);

    deleteRecipe.delete(created.id(), VersionPrecondition.none());

    assertThatThrownBy(() -> getRecipe.get(created.id()))
        .isInstanceOf(RecipeNotFoundException.class);
  }

  @Test
  void aRecipeIsReplacedWholeAndStampedWithTheUpdateTime() {
    var created = createRecipe.create(STEW);
    clock.advanceSeconds(60);

    var replaced = updateRecipe.update(created.id(), SOUP, VersionPrecondition.none());

    assertThat(replaced.id()).isEqualTo(created.id());
    assertThat(replaced.details()).isEqualTo(SOUP);
    assertThat(replaced.createdAt()).isEqualTo(NOW);
    assertThat(replaced.updatedAt()).isEqualTo(NOW.plusSeconds(60));
    assertThat(replaced.version()).isGreaterThan(created.version());
    assertThat(getRecipe.get(created.id())).isEqualTo(replaced);
  }

  @Test
  void replacingWithTheVersionLastSeenSucceeds() {
    var created = createRecipe.create(STEW);

    var replaced =
        updateRecipe.update(
            created.id(), SOUP, VersionPrecondition.anyOf(List.of(created.version())));

    assertThat(replaced.details()).isEqualTo(SOUP);
  }

  @Test
  void replacingWithAStaleVersionFails() {
    var created = createRecipe.create(STEW);
    updateRecipe.update(created.id(), SOUP, VersionPrecondition.none());

    assertThatThrownBy(() ->
            updateRecipe.update(
                created.id(), STEW, VersionPrecondition.anyOf(List.of(created.version()))))
        .isInstanceOf(StaleRecipeException.class);
  }

  @Test
  void replacingAnUnknownRecipeIsNotFoundEvenWithAPrecondition() {
    assertThatThrownBy(() ->
            updateRecipe.update(RecipeId.generate(), SOUP, VersionPrecondition.anyOf(List.of(0L))))
        .isInstanceOf(RecipeNotFoundException.class);
  }

  @Test
  void aRecipeCannotBeRenamedToAnotherRecipesName() {
    createRecipe.create(SOUP);
    var stew = createRecipe.create(STEW);
    var renamed = new RecipeDetails(" soup ", false, 4, STEW.ingredients(), "Simmer.");

    assertThatThrownBy(() -> updateRecipe.update(stew.id(), renamed, VersionPrecondition.none()))
        .isInstanceOf(DuplicateRecipeNameException.class);
  }

  @Test
  void aRecipeMayKeepItsOwnNameInAnyCase() {
    var stew = createRecipe.create(STEW);
    var recased = new RecipeDetails("STEW", false, 6, STEW.ingredients(), "Simmer longer.");

    var replaced = updateRecipe.update(stew.id(), recased, VersionPrecondition.none());

    assertThat(replaced.details().name()).isEqualTo("STEW");
  }

  @Test
  void removingWithAStaleVersionFailsAndKeepsTheRecipe() {
    var created = createRecipe.create(STEW);
    updateRecipe.update(created.id(), SOUP, VersionPrecondition.none());

    assertThatThrownBy(() ->
            deleteRecipe.delete(
                created.id(), VersionPrecondition.anyOf(List.of(created.version()))))
        .isInstanceOf(StaleRecipeException.class);
    assertThat(getRecipe.get(created.id()).details()).isEqualTo(SOUP);
  }

  @Test
  void removingWithTheCurrentVersionSucceeds() {
    var created = createRecipe.create(STEW);

    deleteRecipe.delete(created.id(), VersionPrecondition.anyOf(List.of(created.version())));

    assertThatThrownBy(() -> getRecipe.get(created.id()))
        .isInstanceOf(RecipeNotFoundException.class);
  }

  @Test
  void removingAnUnknownRecipeFails() {
    var unknown = RecipeId.generate();

    assertThatThrownBy(() -> deleteRecipe.delete(unknown, VersionPrecondition.anyOf(List.of(0L))))
        .isInstanceOf(RecipeNotFoundException.class)
        .hasMessageContaining(unknown.toString());
  }

  @Test
  void aRemovedRecipeFreesItsName() {
    var created = createRecipe.create(STEW);
    deleteRecipe.delete(created.id(), VersionPrecondition.none());

    var recreated = createRecipe.create(STEW);

    assertThat(getRecipe.get(recreated.id()).details().name()).isEqualTo("Stew");
  }

  @Test
  void fetchingAnUnknownRecipeFails() {
    var unknown = RecipeId.generate();

    assertThatThrownBy(() -> getRecipe.get(unknown))
        .isInstanceOf(RecipeNotFoundException.class)
        .hasMessageContaining(unknown.toString());
  }
}

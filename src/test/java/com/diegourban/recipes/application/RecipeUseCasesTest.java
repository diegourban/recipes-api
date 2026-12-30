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

    deleteRecipe.delete(created.id());

    assertThatThrownBy(() -> getRecipe.get(created.id()))
        .isInstanceOf(RecipeNotFoundException.class);
  }

  @Test
  void removingAnUnknownRecipeFails() {
    var unknown = RecipeId.generate();

    assertThatThrownBy(() -> deleteRecipe.delete(unknown))
        .isInstanceOf(RecipeNotFoundException.class)
        .hasMessageContaining(unknown.toString());
  }

  @Test
  void aRemovedRecipeFreesItsName() {
    var created = createRecipe.create(STEW);
    deleteRecipe.delete(created.id());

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

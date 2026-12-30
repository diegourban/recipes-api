package com.diegourban.recipes.adapter.in.web;

import com.diegourban.recipes.adapter.in.web.api.RecipesApi;
import com.diegourban.recipes.adapter.in.web.model.RecipeDto;
import com.diegourban.recipes.adapter.in.web.model.RecipePageDto;
import com.diegourban.recipes.adapter.in.web.model.RecipeRequestDto;
import com.diegourban.recipes.application.CreateRecipe;
import com.diegourban.recipes.application.DeleteRecipe;
import com.diegourban.recipes.application.GetRecipe;
import com.diegourban.recipes.application.PageRequest;
import com.diegourban.recipes.application.RecipeSearchCriteria;
import com.diegourban.recipes.application.SearchRecipes;
import com.diegourban.recipes.application.UpdateRecipe;
import com.diegourban.recipes.domain.RecipeId;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
class RecipeController implements RecipesApi {

  private final CreateRecipe createRecipe;
  private final GetRecipe getRecipe;
  private final UpdateRecipe updateRecipe;
  private final DeleteRecipe deleteRecipe;
  private final SearchRecipes searchRecipes;

  RecipeController(
      CreateRecipe createRecipe,
      GetRecipe getRecipe,
      UpdateRecipe updateRecipe,
      DeleteRecipe deleteRecipe,
      SearchRecipes searchRecipes) {
    this.createRecipe = createRecipe;
    this.getRecipe = getRecipe;
    this.updateRecipe = updateRecipe;
    this.deleteRecipe = deleteRecipe;
    this.searchRecipes = searchRecipes;
  }

  @Override
  public ResponseEntity<RecipePageDto> searchRecipes(
      Boolean vegetarian,
      Integer servings,
      List<String> includeIngredient,
      List<String> excludeIngredient,
      String instructions,
      Integer page,
      Integer size) {
    // One constructor call, so every invalid criterion is reported together.
    var criteria =
        new RecipeSearchCriteria(
            vegetarian, servings, includeIngredient, excludeIngredient, instructions);
    var result = searchRecipes.search(criteria, new PageRequest(page, size));
    return ResponseEntity.ok(RecipeWebMapper.toDto(result));
  }

  @Override
  public ResponseEntity<RecipeDto> createRecipe(RecipeRequestDto request) {
    var recipe = createRecipe.create(RecipeWebMapper.toDetails(request));
    var location =
        ServletUriComponentsBuilder.fromCurrentRequest()
            .path("/{id}")
            .buildAndExpand(recipe.id())
            .toUri();
    return ResponseEntity.created(location)
        .eTag(RecipeWebMapper.etag(recipe))
        .body(RecipeWebMapper.toDto(recipe));
  }

  @Override
  public ResponseEntity<RecipeDto> getRecipe(UUID id) {
    var recipe = getRecipe.get(new RecipeId(id));
    return ResponseEntity.ok()
        .eTag(RecipeWebMapper.etag(recipe))
        .body(RecipeWebMapper.toDto(recipe));
  }

  @Override
  public ResponseEntity<RecipeDto> updateRecipe(UUID id, RecipeRequestDto request, String ifMatch) {
    var recipe =
        updateRecipe.update(
            new RecipeId(id), RecipeWebMapper.toDetails(request), IfMatch.parse(ifMatch));
    return ResponseEntity.ok()
        .eTag(RecipeWebMapper.etag(recipe))
        .body(RecipeWebMapper.toDto(recipe));
  }

  @Override
  public ResponseEntity<Void> deleteRecipe(UUID id, String ifMatch) {
    deleteRecipe.delete(new RecipeId(id), IfMatch.parse(ifMatch));
    return ResponseEntity.noContent().build();
  }
}

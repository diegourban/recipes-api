package com.diegourban.recipes.adapter.out.persistence;

import com.diegourban.recipes.application.RecipeRepository;
import com.diegourban.recipes.domain.Recipe;
import com.diegourban.recipes.domain.RecipeId;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * {@link RecipeRepository} backed by PostgreSQL through JPA. Each method is one transaction; the
 * application layer stays free of transaction handling (ADR 0001).
 */
@Component
class JpaRecipeRepository implements RecipeRepository {

  private final RecipeJpaRepository entities;

  JpaRecipeRepository(RecipeJpaRepository entities) {
    this.entities = entities;
  }

  @Override
  @Transactional
  public Recipe add(Recipe recipe) {
    var entity = new RecipeEntity(recipe.id().value());
    RecipeEntityMapper.copyInto(entity, recipe);
    return RecipeEntityMapper.toDomain(entities.saveAndFlush(entity));
  }

  @Override
  @Transactional(readOnly = true)
  public Optional<Recipe> findById(RecipeId id) {
    return entities.findByPublicId(id.value()).map(RecipeEntityMapper::toDomain);
  }
}

package com.diegourban.recipes.adapter.out.persistence;

import com.diegourban.recipes.application.DuplicateRecipeNameException;
import com.diegourban.recipes.application.RecipeRepository;
import com.diegourban.recipes.domain.Recipe;
import com.diegourban.recipes.domain.RecipeId;
import java.util.Optional;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * {@link RecipeRepository} backed by PostgreSQL through JPA. Each method is one transaction; the
 * application layer stays free of transaction handling (ADR 0001).
 */
@Component
class JpaRecipeRepository implements RecipeRepository {

  /** Unique index on {@code lower(recipe.name)}; see the Liquibase changelog. */
  private static final String UNIQUE_NAME_CONSTRAINT = "uk_recipe_name";

  private final RecipeJpaRepository entities;

  JpaRecipeRepository(RecipeJpaRepository entities) {
    this.entities = entities;
  }

  @Override
  @Transactional
  public Recipe add(Recipe recipe) {
    var entity = new RecipeEntity(recipe.id().value());
    RecipeEntityMapper.copyInto(entity, recipe);
    try {
      return RecipeEntityMapper.toDomain(entities.saveAndFlush(entity));
    } catch (DataIntegrityViolationException e) {
      // A concurrent add took the name between the use case's check and this insert.
      if (violates(e, UNIQUE_NAME_CONSTRAINT)) {
        throw new DuplicateRecipeNameException(recipe.details().name());
      }
      throw e;
    }
  }

  @Override
  @Transactional(readOnly = true)
  public Optional<Recipe> findById(RecipeId id) {
    return entities.findByPublicId(id.value()).map(RecipeEntityMapper::toDomain);
  }

  @Override
  @Transactional
  public boolean remove(RecipeId id) {
    var entity = entities.findByPublicId(id.value());
    entity.ifPresent(entities::delete);
    return entity.isPresent();
  }

  @Override
  @Transactional(readOnly = true)
  public boolean existsWithName(String name) {
    return entities.isNameTaken(name);
  }

  private static boolean violates(DataIntegrityViolationException e, String constraint) {
    for (Throwable cause = e; cause != null; cause = cause.getCause()) {
      if (cause instanceof ConstraintViolationException violation) {
        return constraint.equalsIgnoreCase(violation.getConstraintName());
      }
    }
    return false;
  }
}

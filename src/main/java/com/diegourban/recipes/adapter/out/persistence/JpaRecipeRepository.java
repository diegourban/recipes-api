package com.diegourban.recipes.adapter.out.persistence;

import com.diegourban.recipes.application.DuplicateRecipeNameException;
import com.diegourban.recipes.application.Page;
import com.diegourban.recipes.application.PageRequest;
import com.diegourban.recipes.application.RecipeNotFoundException;
import com.diegourban.recipes.application.RecipeRepository;
import com.diegourban.recipes.application.RecipeSearchCriteria;
import com.diegourban.recipes.application.StaleRecipeException;
import com.diegourban.recipes.application.VersionPrecondition;
import com.diegourban.recipes.domain.Recipe;
import com.diegourban.recipes.domain.RecipeId;
import java.util.Optional;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Isolation;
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
    return store(entity, recipe);
  }

  @Override
  @Transactional
  public Recipe update(Recipe recipe) {
    var entity =
        entities
            .findByPublicId(recipe.id().value())
            .orElseThrow(() -> new RecipeNotFoundException(recipe.id()));
    // The use case read the Recipe in an earlier transaction; another write may have landed since.
    if (entity.version() != recipe.version()) {
      throw new StaleRecipeException(recipe.id());
    }
    RecipeEntityMapper.copyInto(entity, recipe);
    try {
      return store(entity, recipe);
    } catch (ObjectOptimisticLockingFailureException e) {
      // Another write committed between loading the Recipe and saving it.
      throw new StaleRecipeException(recipe.id());
    }
  }

  private Recipe store(RecipeEntity entity, Recipe recipe) {
    try {
      return RecipeEntityMapper.toDomain(entities.saveAndFlush(entity));
    } catch (DataIntegrityViolationException e) {
      // A concurrent write took the name between the use case's check and this one.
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

  /**
   * The count, the page and the page's Ingredients are separate queries. {@code REPEATABLE READ}
   * makes them all read one snapshot, so a Recipe removed meanwhile can't show up without its
   * Ingredients (which the domain would reject as invalid).
   */
  @Override
  @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
  public Page<Recipe> search(RecipeSearchCriteria criteria, PageRequest pageRequest) {
    var result =
        entities.findAll(
            RecipeSpecifications.matching(criteria),
            org.springframework.data.domain.PageRequest.of(pageRequest.page(), pageRequest.size()));
    return new Page<>(
        result.getContent().stream().map(RecipeEntityMapper::toDomain).toList(),
        pageRequest,
        result.getTotalElements());
  }

  @Override
  @Transactional
  public boolean remove(RecipeId id, VersionPrecondition precondition) {
    var publicId = id.value();
    if (precondition.isUnconditional()) {
      return entities.deleteByPublicId(publicId) > 0;
    }
    var versions = precondition.versions();
    if (!versions.isEmpty() && entities.deleteByPublicIdAndVersionIn(publicId, versions) > 0) {
      return true;
    }
    if (entities.existsByPublicId(publicId)) {
      throw new StaleRecipeException(id);
    }
    return false;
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

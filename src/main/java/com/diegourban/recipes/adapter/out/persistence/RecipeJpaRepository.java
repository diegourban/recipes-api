package com.diegourban.recipes.adapter.out.persistence;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface RecipeJpaRepository
    extends JpaRepository<RecipeEntity, Long>, JpaSpecificationExecutor<RecipeEntity> {

  /**
   * Loads the Recipe and its Ingredients in one query. Loading Ingredients lazily in a second query
   * could see them already removed by a concurrent delete, leaving an invalid Recipe.
   */
  @EntityGraph(attributePaths = "ingredients")
  Optional<RecipeEntity> findByPublicId(UUID publicId);

  boolean existsByPublicId(UUID publicId);

  /**
   * One atomic statement, so concurrent removals can't both succeed. The {@code @Query} is what
   * makes it a single statement; a derived delete would load and remove entities one by one.
   * Ingredient rows go through the foreign key's {@code ON DELETE CASCADE}.
   */
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query("delete from RecipeEntity r where r.publicId = :publicId")
  int deleteByPublicId(@Param("publicId") UUID publicId);

  /** Removes the Recipe only if it is at one of the given versions, atomically. */
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query("delete from RecipeEntity r where r.publicId = :publicId and r.version in :versions")
  int deleteByPublicIdAndVersionIn(
      @Param("publicId") UUID publicId, @Param("versions") Collection<Long> versions);

  /**
   * Whether any Recipe has this name, ignoring case. Hand-written so it matches the unique index on
   * {@code lower(name)}; a derived {@code ...IgnoreCase} query would use {@code upper()} and miss
   * it.
   */
  @Query("select count(r) > 0 from RecipeEntity r where lower(r.name) = lower(:name)")
  boolean isNameTaken(@Param("name") String name);
}

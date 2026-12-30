package com.diegourban.recipes.adapter.out.persistence;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface RecipeJpaRepository extends JpaRepository<RecipeEntity, Long> {

  Optional<RecipeEntity> findByPublicId(UUID publicId);

  /**
   * Whether any Recipe has this name, ignoring case. Hand-written so it matches the unique index on
   * {@code lower(name)}; a derived {@code ...IgnoreCase} query would use {@code upper()} and miss
   * it.
   */
  @Query("select count(r) > 0 from RecipeEntity r where lower(r.name) = lower(:name)")
  boolean isNameTaken(@Param("name") String name);
}

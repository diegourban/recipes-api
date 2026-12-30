package com.diegourban.recipes.adapter.out.persistence;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface RecipeJpaRepository extends JpaRepository<RecipeEntity, Long> {

  Optional<RecipeEntity> findByPublicId(UUID publicId);
}

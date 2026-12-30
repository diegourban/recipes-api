package com.diegourban.recipes.adapter.out.persistence;

import com.diegourban.recipes.application.RecipeSearchCriteria;
import jakarta.persistence.criteria.CriteriaQuery;
import org.springframework.data.jpa.domain.Specification;

/** Translates Search criteria into a JPA query (one composable piece per criterion). */
final class RecipeSpecifications {

  private RecipeSpecifications() {}

  /**
   * Recipes matching every criterion, sorted by name ignoring case, then by public id. The sort is
   * part of the specification because Spring's {@code Sort} cannot express {@code lower(name)}.
   */
  static Specification<RecipeEntity> matching(RecipeSearchCriteria criteria) {
    return (root, query, builder) -> {
      if (!isCount(query)) {
        query.orderBy(
            builder.asc(builder.lower(root.get("name"))), builder.asc(root.get("publicId")));
      }
      return builder.conjunction();
    };
  }

  private static boolean isCount(CriteriaQuery<?> query) {
    return Long.class.equals(query.getResultType()) || long.class.equals(query.getResultType());
  }
}

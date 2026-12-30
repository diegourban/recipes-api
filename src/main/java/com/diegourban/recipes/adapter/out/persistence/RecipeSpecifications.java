package com.diegourban.recipes.adapter.out.persistence;

import com.diegourban.recipes.application.RecipeSearchCriteria;
import jakarta.persistence.criteria.CriteriaQuery;
import org.springframework.data.jpa.domain.Specification;

/** Translates Search criteria into a JPA query, one composable piece per criterion. */
final class RecipeSpecifications {

  private RecipeSpecifications() {}

  /** Recipes matching every criterion that is set, sorted by name ignoring case, then by id. */
  static Specification<RecipeEntity> matching(RecipeSearchCriteria criteria) {
    var specification = sortedByName();
    if (criteria.vegetarian() != null) {
      specification = specification.and(isVegetarian(criteria.vegetarian()));
    }
    if (criteria.servings() != null) {
      specification = specification.and(hasServings(criteria.servings()));
    }
    return specification;
  }

  private static Specification<RecipeEntity> isVegetarian(boolean vegetarian) {
    return (root, query, builder) -> builder.equal(root.get("vegetarian"), vegetarian);
  }

  private static Specification<RecipeEntity> hasServings(int servings) {
    return (root, query, builder) -> builder.equal(root.get("servings"), servings);
  }

  /**
   * Every Recipe, sorted by name ignoring case, then by public id. The sort lives in a
   * specification because Spring's {@code Sort} cannot express {@code lower(name)}; it is skipped
   * for the count query.
   */
  private static Specification<RecipeEntity> sortedByName() {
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

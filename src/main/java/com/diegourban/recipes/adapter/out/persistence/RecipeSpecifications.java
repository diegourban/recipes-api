package com.diegourban.recipes.adapter.out.persistence;

import com.diegourban.recipes.application.RecipeSearchCriteria;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

/** Translates Search criteria into a JPA query, one composable piece per criterion. */
final class RecipeSpecifications {

  private static final char ESCAPE = '\\';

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
    for (var term : criteria.includedIngredients()) {
      specification = specification.and(hasIngredientContaining(term));
    }
    for (var term : criteria.excludedIngredients()) {
      specification = specification.and(Specification.not(hasIngredientContaining(term)));
    }
    if (criteria.instructions() != null) {
      specification = specification.and(hasInstructionsContaining(criteria.instructions()));
    }
    return specification;
  }

  /**
   * The Instructions contain the text, ignoring case: {@code lower(instructions) LIKE lower(?)},
   * which the trigram index on {@code lower(instructions)} can serve.
   */
  private static Specification<RecipeEntity> hasInstructionsContaining(String text) {
    return (root, query, builder) -> containsIgnoringCase(builder, root.get("instructions"), text);
  }

  /**
   * Some Ingredient's name contains the term, ignoring case: an {@code EXISTS} subquery using
   * {@code lower(name) LIKE lower(?)}. The pattern is bound as a parameter (Hibernate binds
   * criteria literals by default), and the trigram index on {@code lower(name)} can serve the
   * match.
   */
  private static Specification<RecipeEntity> hasIngredientContaining(String term) {
    return (root, query, builder) -> {
      var subquery = query.subquery(Integer.class);
      var recipe = subquery.correlate(root);
      var ingredient = recipe.join("ingredients");
      subquery
          .select(builder.literal(1))
          .where(containsIgnoringCase(builder, ingredient.get("name"), term));
      return builder.exists(subquery);
    };
  }

  private static Predicate containsIgnoringCase(
      CriteriaBuilder builder, Expression<String> text, String term) {
    return builder.like(
        builder.lower(text), builder.lower(builder.literal(containsPattern(term))), ESCAPE);
  }

  /** A LIKE pattern matching the term anywhere, with the term's own wildcards made literal. */
  private static String containsPattern(String term) {
    var escaped = term.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    return "%" + escaped + "%";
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

package com.diegourban.recipes.adapter.out.persistence;

import com.diegourban.recipes.application.PageRequest;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.hibernate.annotations.BatchSize;

/**
 * Persistence model of a Recipe. The sequence-backed {@code id} never leaves this adapter; {@code
 * publicId} is the Recipe's identity everywhere else (ADR 0006).
 */
@Entity
@Table(name = "recipe")
class RecipeEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "recipe_id")
  @SequenceGenerator(name = "recipe_id", sequenceName = "recipe_id_seq", allocationSize = 50)
  private Long id;

  @Column(name = "public_id", nullable = false, unique = true, updatable = false)
  private UUID publicId;

  @Column(name = "name", nullable = false, length = 200)
  private String name;

  @Column(name = "vegetarian", nullable = false)
  private boolean vegetarian;

  @Column(name = "servings", nullable = false)
  private int servings;

  /** Loaded for a whole page of Recipes in one query, up to the largest page. */
  @ElementCollection
  @BatchSize(size = PageRequest.MAX_SIZE)
  @CollectionTable(name = "ingredient", joinColumns = @JoinColumn(name = "recipe_id"))
  @OrderColumn(name = "position")
  private List<IngredientEmbeddable> ingredients = new ArrayList<>();

  @Column(name = "instructions", nullable = false, columnDefinition = "text")
  private String instructions;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  @Version
  @Column(name = "version", nullable = false)
  private long version;

  protected RecipeEntity() {}

  RecipeEntity(UUID publicId) {
    this.publicId = publicId;
  }

  UUID publicId() {
    return publicId;
  }

  String name() {
    return name;
  }

  boolean vegetarian() {
    return vegetarian;
  }

  int servings() {
    return servings;
  }

  List<IngredientEmbeddable> ingredients() {
    return ingredients;
  }

  String instructions() {
    return instructions;
  }

  Instant createdAt() {
    return createdAt;
  }

  Instant updatedAt() {
    return updatedAt;
  }

  long version() {
    return version;
  }

  void setDetails(
      String name,
      boolean vegetarian,
      int servings,
      List<IngredientEmbeddable> ingredients,
      String instructions) {
    this.name = name;
    this.vegetarian = vegetarian;
    this.servings = servings;
    this.ingredients.clear();
    this.ingredients.addAll(ingredients);
    this.instructions = instructions;
  }

  void setTimestamps(Instant createdAt, Instant updatedAt) {
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
  }
}

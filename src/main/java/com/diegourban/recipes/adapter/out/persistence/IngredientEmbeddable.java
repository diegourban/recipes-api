package com.diegourban.recipes.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
class IngredientEmbeddable {

  @Column(name = "name", nullable = false, length = 100)
  private String name;

  @Column(name = "quantity", length = 50)
  private String quantity;

  protected IngredientEmbeddable() {}

  IngredientEmbeddable(String name, String quantity) {
    this.name = name;
    this.quantity = quantity;
  }

  String name() {
    return name;
  }

  String quantity() {
    return quantity;
  }
}

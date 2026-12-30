package com.diegourban.recipes;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;

@IntegrationTest
class RecipeIT {

  @Autowired RestTestClient client;

  @Test
  void anAddedRecipeCanBeFetchedById() {
    // Unique, because other test classes share this database and Recipe names must be unique.
    var name = "Potato leek soup " + UUID.randomUUID();
    var created =
        client
            .post()
            .uri("/recipes")
            .contentType(MediaType.APPLICATION_JSON)
            .body(
                Map.of(
                    "name",
                    "  " + name + " ",
                    "vegetarian",
                    true,
                    "servings",
                    4,
                    "ingredients",
                    java.util.List.of(
                        Map.of("name", "potatoes", "quantity", "500 g"),
                        Map.of("name", "leek"),
                        Map.of("name", "vegetable stock", "quantity", "1 l")),
                    "instructions",
                    "Sweat the leek, add potatoes and stock, simmer and blend."))
            .exchange()
            .expectStatus()
            .isCreated()
            .expectHeader()
            .exists(HttpHeaders.ETAG)
            .expectBody()
            .jsonPath("$.id")
            .isNotEmpty()
            .jsonPath("$.name")
            .isEqualTo(name)
            .jsonPath("$.createdAt")
            .isNotEmpty()
            .jsonPath("$.updatedAt")
            .isNotEmpty()
            .returnResult();

    var location = created.getResponseHeaders().getLocation();
    var etag = created.getResponseHeaders().getETag();
    assertThat(location).isNotNull();
    assertThat(location.getPath()).matches("/recipes/[0-9a-f-]{36}");

    client
        .get()
        .uri(location)
        .exchange()
        .expectStatus()
        .isOk()
        .expectHeader()
        .valueEquals(HttpHeaders.ETAG, etag)
        .expectBody()
        .jsonPath("$.name")
        .isEqualTo(name)
        .jsonPath("$.vegetarian")
        .isEqualTo(true)
        .jsonPath("$.servings")
        .isEqualTo(4)
        .jsonPath("$.ingredients[*].name")
        .isEqualTo(java.util.List.of("potatoes", "leek", "vegetable stock"))
        .jsonPath("$.ingredients[0].quantity")
        .isEqualTo("500 g")
        .jsonPath("$.ingredients[1].quantity")
        .doesNotExist()
        .jsonPath("$.instructions")
        .isEqualTo("Sweat the leek, add potatoes and stock, simmer and blend.");
  }
}

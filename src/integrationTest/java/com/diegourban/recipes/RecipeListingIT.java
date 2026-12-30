package com.diegourban.recipes;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.persistence.EntityManagerFactory;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.client.RestTestClient;

@IntegrationTest
@TestPropertySource(properties = "spring.jpa.properties.hibernate.generate_statistics=true")
class RecipeListingIT {

  @Autowired RestTestClient client;
  @Autowired JdbcClient jdbc;
  @Autowired EntityManagerFactory entityManagerFactory;

  @BeforeEach
  void startWithAnEmptyCollection() {
    jdbc.sql("delete from recipe").update();
  }

  @Test
  void anEmptyCollectionGivesAnEmptyPage() {
    client
        .get()
        .uri("/recipes")
        .exchange()
        .expectStatus()
        .isOk()
        .expectBody()
        .jsonPath("$.content")
        .isEmpty()
        .jsonPath("$.page")
        .isEqualTo(0)
        .jsonPath("$.size")
        .isEqualTo(20)
        .jsonPath("$.totalElements")
        .isEqualTo(0)
        .jsonPath("$.totalPages")
        .isEqualTo(0);
  }

  @Test
  void recipesComeSortedByNameIgnoringCaseOnePageAtATime() {
    for (var name : List.of("banana bread", "Apple pie", "carrot cake", "Date loaf", "eclair")) {
      add(name);
    }

    client
        .get()
        .uri("/recipes?page=0&size=2")
        .exchange()
        .expectStatus()
        .isOk()
        .expectBody()
        .jsonPath("$.content[*].name")
        .isEqualTo(List.of("Apple pie", "banana bread"))
        .jsonPath("$.content[0].ingredients[0].name")
        .isEqualTo("flour")
        .jsonPath("$.totalElements")
        .isEqualTo(5)
        .jsonPath("$.totalPages")
        .isEqualTo(3);
    client
        .get()
        .uri("/recipes?page=2&size=2")
        .exchange()
        .expectBody()
        .jsonPath("$.content[*].name")
        .isEqualTo(List.of("eclair"))
        .jsonPath("$.page")
        .isEqualTo(2);
  }

  @Test
  void invalidPagingIsABadRequestNamingEachField() {
    for (var query : List.of("size=0", "size=101", "page=-1")) {
      client
          .get()
          .uri("/recipes?" + query)
          .exchange()
          .expectStatus()
          .isBadRequest()
          .expectHeader()
          .contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
          .expectBody()
          .jsonPath("$.errors[0].field")
          .isEqualTo(query.substring(0, query.indexOf('=')));
    }
    client
        .get()
        .uri("/recipes?size=abc")
        .exchange()
        .expectStatus()
        .isBadRequest()
        .expectHeader()
        .contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON);
  }

  /**
   * Compares two full pages on purpose: for a partial first page Spring Data skips the count query,
   * so such a page costs one query fewer, which is fine but would make the numbers differ.
   */
  @Test
  void aPageCostsTheSameNumberOfQueriesWhateverItsSize() {
    for (int i = 0; i < 20; i++) {
      add("Recipe " + i);
    }

    var smallPage = queriesFor("/recipes?size=2");
    var fullPage = queriesFor("/recipes?size=20");

    assertThat(fullPage).isEqualTo(smallPage);
  }

  @Test
  void removingRecipesWhileListingNeverMakesAPageFail() throws Exception {
    var locations = new ArrayList<URI>();
    for (int i = 0; i < 30; i++) {
      locations.add(add("Volatile " + i));
    }
    var tasks = new ArrayList<Callable<Integer>>();
    for (int i = 0; i < 30; i++) {
      var location = locations.get(i);
      tasks.add(() -> client.delete().uri(location).exchange().returnResult().getStatus().value());
      tasks.add(() ->
          client.get().uri("/recipes?size=100").exchange().returnResult().getStatus().value());
    }

    List<Integer> statuses;
    try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
      statuses = executor.invokeAll(tasks).stream().map(f -> f.resultNow()).toList();
    }

    assertThat(statuses).isSubsetOf(200, 204);
  }

  private long queriesFor(String uri) {
    var statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
    statistics.clear();
    client.get().uri(uri).exchange().expectStatus().isOk();
    return statistics.getPrepareStatementCount();
  }

  private URI add(String name) {
    return client
        .post()
        .uri("/recipes")
        .contentType(MediaType.APPLICATION_JSON)
        .body(
            Map.of(
                "name",
                name,
                "vegetarian",
                true,
                "servings",
                4,
                "ingredients",
                List.of(Map.of("name", "flour"), Map.of("name", "sugar")),
                "instructions",
                "Bake."))
        .exchange()
        .expectStatus()
        .isCreated()
        .returnResult()
        .getResponseHeaders()
        .getLocation();
  }
}

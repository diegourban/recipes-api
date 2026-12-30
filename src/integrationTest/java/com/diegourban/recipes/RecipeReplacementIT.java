package com.diegourban.recipes;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;

@IntegrationTest
class RecipeReplacementIT {

  @Autowired RestTestClient client;

  @Test
  void aRecipeIsReplacedWholeWithANewETag() {
    var created = add(recipe("Stew " + UUID.randomUUID()));
    var newName = "Soup " + UUID.randomUUID();
    var replacement = recipe(newName);
    replacement.put(
        "ingredients",
        List.of(Map.of("name", "potatoes", "quantity", "300 g"), Map.of("name", "leek")));
    replacement.put("vegetarian", true);
    replacement.put("servings", 2);

    var result =
        replace(created.location(), replacement, null)
            .expectStatus()
            .isOk()
            .expectBody()
            .jsonPath("$.id")
            .isEqualTo(created.id())
            .jsonPath("$.name")
            .isEqualTo(newName)
            .jsonPath("$.vegetarian")
            .isEqualTo(true)
            .jsonPath("$.servings")
            .isEqualTo(2)
            .jsonPath("$.ingredients[*].name")
            .isEqualTo(List.of("potatoes", "leek"))
            .jsonPath("$.createdAt")
            .isEqualTo(created.createdAt())
            .jsonPath("$.updatedAt")
            .value(
                String.class, updatedAt -> assertThat(updatedAt).isNotEqualTo(created.updatedAt()))
            .returnResult();

    var newEtag = result.getResponseHeaders().getETag();
    assertThat(newEtag).isNotNull().isNotEqualTo(created.etag());
    client
        .get()
        .uri(created.location())
        .exchange()
        .expectHeader()
        .valueEquals(HttpHeaders.ETAG, newEtag)
        .expectBody()
        .jsonPath("$.ingredients[*].name")
        .isEqualTo(List.of("potatoes", "leek"));
  }

  @Test
  void aRecipeCannotBeRenamedToAnotherRecipesName() {
    var taken = "Taken " + UUID.randomUUID();
    add(recipe(taken));
    var other = add(recipe("Other " + UUID.randomUUID()));

    replace(other.location(), recipe(" " + taken.toLowerCase() + " "), null)
        .expectStatus()
        .isEqualTo(HttpStatus.CONFLICT);
  }

  @Test
  void aRecipeMayKeepItsOwnNameInAnyCase() {
    var name = "Keep " + UUID.randomUUID();
    var created = add(recipe(name));

    replace(created.location(), recipe(name.toUpperCase()), null).expectStatus().isOk();
  }

  @Test
  void replacingWithTheCurrentETagSucceedsAndWithAStaleOneFails() {
    var created = add(recipe("Guarded " + UUID.randomUUID()));

    replace(created.location(), recipe("Guarded " + UUID.randomUUID()), created.etag())
        .expectStatus()
        .isOk();
    replace(created.location(), recipe("Guarded " + UUID.randomUUID()), created.etag())
        .expectStatus()
        .isEqualTo(HttpStatus.PRECONDITION_FAILED)
        .expectHeader()
        .contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
        .expectBody()
        .jsonPath("$.status")
        .isEqualTo(412);
  }

  @Test
  void removingWithAStaleETagFailsAndWithTheCurrentOneSucceeds() {
    var created = add(recipe("Removable " + UUID.randomUUID()));
    var currentEtag =
        replace(created.location(), recipe("Removable " + UUID.randomUUID()), null)
            .expectStatus()
            .isOk()
            .returnResult()
            .getResponseHeaders()
            .getETag();

    remove(created.location(), created.etag())
        .expectStatus()
        .isEqualTo(HttpStatus.PRECONDITION_FAILED);
    client.get().uri(created.location()).exchange().expectStatus().isOk();

    remove(created.location(), currentEtag).expectStatus().isNoContent();
  }

  @Test
  void ifMatchAnyAcceptsTheCurrentRecipeButAWeakETagNeverMatches() {
    var created = add(recipe("Tagged " + UUID.randomUUID()));
    var version = created.etag();

    replace(created.location(), recipe("Tagged " + UUID.randomUUID()), "*").expectStatus().isOk();
    remove(created.location(), "W/" + version)
        .expectStatus()
        .isEqualTo(HttpStatus.PRECONDITION_FAILED);
  }

  @Test
  void anETagMatchesOnlyCharacterForCharacter() {
    var created = add(recipe("Exact " + UUID.randomUUID()));
    var version = created.etag().replace("\"", "");

    remove(created.location(), "\"0" + version + "\"")
        .expectStatus()
        .isEqualTo(HttpStatus.PRECONDITION_FAILED);
  }

  @Test
  void anUnknownRecipeIsNotFoundEvenWithIfMatch() {
    var unknown = URI.create("/recipes/" + UUID.randomUUID());

    replace(unknown, recipe("Ghost " + UUID.randomUUID()), "\"0\"").expectStatus().isNotFound();
    remove(unknown, "\"0\"").expectStatus().isNotFound();
  }

  @Test
  void anInvalidReplacementIsRejectedLikeAnInvalidAddition() {
    var created = add(recipe("Valid " + UUID.randomUUID()));
    var invalid = recipe(" ");
    invalid.put("servings", 0);

    replace(created.location(), invalid, null)
        .expectStatus()
        .isBadRequest()
        .expectBody()
        .jsonPath("$.errors[*].field")
        .isEqualTo(List.of("name", "servings"));
  }

  @Test
  void concurrentReplacementsWithTheSameETagLetExactlyOneSucceed() throws Exception {
    var created = add(recipe("Contested " + UUID.randomUUID()));
    Callable<Integer> replaceOnce =
        () ->
            replace(created.location(), recipe("Contested " + UUID.randomUUID()), created.etag())
                .returnResult()
                .getStatus()
                .value();

    var statuses = runConcurrently(replaceOnce);

    assertThat(statuses).containsOnly(200, 412);
    assertThat(statuses).filteredOn(status -> status == 200).hasSize(1);
  }

  @Test
  void concurrentRemovalsLetExactlyOneSucceed() throws Exception {
    var created = add(recipe("Doomed " + UUID.randomUUID()));
    Callable<Integer> removeOnce =
        () -> remove(created.location(), null).returnResult().getStatus().value();

    var statuses = runConcurrently(removeOnce);

    assertThat(statuses).containsOnly(204, 404);
    assertThat(statuses).filteredOn(status -> status == 204).hasSize(1);
  }

  @Test
  void concurrentReplacementsAndRemovalsWithTheSameETagLetExactlyOneSucceed() throws Exception {
    var created = add(recipe("Raced " + UUID.randomUUID()));
    Callable<Integer> replaceOnce =
        () ->
            replace(created.location(), recipe("Raced " + UUID.randomUUID()), created.etag())
                .returnResult()
                .getStatus()
                .value();
    Callable<Integer> removeOnce =
        () -> remove(created.location(), created.etag()).returnResult().getStatus().value();
    var tasks =
        IntStream.range(0, 10).mapToObj(i -> i % 2 == 0 ? replaceOnce : removeOnce).toList();

    var statuses = runConcurrently(tasks);

    assertThat(statuses).isSubsetOf(200, 204, 404, 412);
    assertThat(statuses).filteredOn(status -> status == 200 || status == 204).hasSize(1);
  }

  private static List<Integer> runConcurrently(Callable<Integer> task) throws Exception {
    return runConcurrently(IntStream.range(0, 10).mapToObj(i -> task).toList());
  }

  private static List<Integer> runConcurrently(List<Callable<Integer>> tasks) throws Exception {
    try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
      return executor.invokeAll(tasks).stream().map(f -> f.resultNow()).toList();
    }
  }

  private record Created(
      URI location, String id, String etag, String createdAt, String updatedAt) {}

  private Created add(Map<String, Object> body) {
    var result =
        client
            .post()
            .uri("/recipes")
            .contentType(MediaType.APPLICATION_JSON)
            .body(body)
            .exchange()
            .expectStatus()
            .isCreated()
            .expectBody(Map.class)
            .returnResult();
    var json = result.getResponseBody();
    return new Created(
        result.getResponseHeaders().getLocation(),
        (String) json.get("id"),
        result.getResponseHeaders().getETag(),
        (String) json.get("createdAt"),
        (String) json.get("updatedAt"));
  }

  private RestTestClient.ResponseSpec replace(
      URI location, Map<String, Object> body, String ifMatch) {
    var request = client.put().uri(location).contentType(MediaType.APPLICATION_JSON);
    if (ifMatch != null) {
      request = request.header(HttpHeaders.IF_MATCH, ifMatch);
    }
    return request.body(body).exchange();
  }

  private RestTestClient.ResponseSpec remove(URI location, String ifMatch) {
    var request = client.delete().uri(location);
    if (ifMatch != null) {
      request = request.header(HttpHeaders.IF_MATCH, ifMatch);
    }
    return request.exchange();
  }

  private static Map<String, Object> recipe(String name) {
    var body = new HashMap<String, Object>();
    body.put("name", name);
    body.put("vegetarian", false);
    body.put("servings", 4);
    body.put("ingredients", List.of(Map.of("name", "beef", "quantity", "1 kg")));
    body.put("instructions", "Simmer for two hours.");
    return body;
  }
}

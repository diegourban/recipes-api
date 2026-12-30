package com.diegourban.recipes;

import static org.assertj.core.api.Assertions.assertThat;

import com.diegourban.recipes.application.Page;
import com.diegourban.recipes.application.PageRequest;
import com.diegourban.recipes.application.RecipeRepository;
import com.diegourban.recipes.application.RecipeSearchCriteria;
import com.diegourban.recipes.application.VersionPrecondition;
import com.diegourban.recipes.domain.Recipe;
import com.diegourban.recipes.domain.RecipeId;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;

/**
 * An unexpected failure, simulated by a repository that always throws, is logged and answered as a
 * generic 500 Problem Details that reveals nothing about the cause.
 */
@IntegrationTest
@Import(UnexpectedErrorIT.FailingRepositoryConfiguration.class)
@ExtendWith(OutputCaptureExtension.class)
class UnexpectedErrorIT {

  private static final String INTERNAL_DETAIL = "connection to db-7 refused";

  @Autowired RestTestClient client;

  @Test
  void anUnexpectedFailureIsAGeneric500ProblemAndIsLogged(CapturedOutput output) {
    var body =
        client
            .get()
            .uri("/recipes/{id}", UUID.randomUUID())
            .exchange()
            .expectStatus()
            .isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR)
            .expectHeader()
            .contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
            .expectBody(String.class)
            .returnResult()
            .getResponseBody();

    assertThat(body).contains("\"status\":500").doesNotContain(INTERNAL_DETAIL);
    assertThat(output).contains(INTERNAL_DETAIL);
  }

  @TestConfiguration(proxyBeanMethods = false)
  static class FailingRepositoryConfiguration {

    @Bean
    @Primary
    RecipeRepository failingRecipeRepository() {
      return new RecipeRepository() {
        @Override
        public Recipe add(Recipe recipe) {
          throw failure();
        }

        @Override
        public boolean existsWithName(String name) {
          throw failure();
        }

        @Override
        public Recipe update(Recipe recipe) {
          throw failure();
        }

        @Override
        public Optional<Recipe> findById(RecipeId id) {
          throw failure();
        }

        @Override
        public Page<Recipe> search(RecipeSearchCriteria criteria, PageRequest pageRequest) {
          throw failure();
        }

        @Override
        public boolean remove(RecipeId id, VersionPrecondition precondition) {
          throw failure();
        }

        private IllegalStateException failure() {
          return new IllegalStateException(INTERNAL_DETAIL);
        }
      };
    }
  }
}

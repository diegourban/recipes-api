package com.diegourban.recipes.config;

import com.diegourban.recipes.application.CreateRecipe;
import com.diegourban.recipes.application.DeleteRecipe;
import com.diegourban.recipes.application.GetRecipe;
import com.diegourban.recipes.application.RecipeRepository;
import com.diegourban.recipes.application.UpdateRecipe;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Wires the framework-free use cases as Spring beans (ADR 0001). */
@Configuration(proxyBeanMethods = false)
class UseCaseConfiguration {

  @Bean
  Clock clock() {
    return Clock.systemUTC();
  }

  @Bean
  CreateRecipe createRecipe(RecipeRepository recipes, Clock clock) {
    return new CreateRecipe(recipes, clock);
  }

  @Bean
  GetRecipe getRecipe(RecipeRepository recipes) {
    return new GetRecipe(recipes);
  }

  @Bean
  UpdateRecipe updateRecipe(RecipeRepository recipes, Clock clock) {
    return new UpdateRecipe(recipes, clock);
  }

  @Bean
  DeleteRecipe deleteRecipe(RecipeRepository recipes) {
    return new DeleteRecipe(recipes);
  }
}

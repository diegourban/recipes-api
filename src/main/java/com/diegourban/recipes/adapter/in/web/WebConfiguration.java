package com.diegourban.recipes.adapter.in.web;

import java.util.Collection;
import org.springframework.context.annotation.Configuration;
import org.springframework.format.FormatterRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** HTTP binding rules that differ from Spring MVC's defaults. */
@Configuration(proxyBeanMethods = false)
class WebConfiguration implements WebMvcConfigurer {

  /**
   * By default Spring splits a single query value on commas when binding it to a list, so {@code
   * includeIngredient=salt, to taste} would become two terms. The contract says a list parameter is
   * repeated, one term per occurrence; without this converter a single value becomes a one-item
   * list instead.
   */
  @Override
  public void addFormatters(FormatterRegistry registry) {
    registry.removeConvertible(String.class, Collection.class);
  }
}

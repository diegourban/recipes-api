package com.diegourban.recipes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

/**
 * Outside the {@code local} profile there are no default database credentials: an environment that
 * forgets to configure the database fails at startup, saying why, instead of connecting with
 * guessed ones.
 */
@ExtendWith(OutputCaptureExtension.class)
class MissingDatabaseConfigurationIT {

  @Test
  void startingWithoutDatabaseConfigurationFailsFastAndSaysWhy(CapturedOutput output) {
    // An empty URL on the command line outranks any SPRING_DATASOURCE_URL in the developer's shell.
    assertThatThrownBy(() ->
        new SpringApplicationBuilder(RecipesApiApplication.class)
            .properties("server.port=0", "management.server.port=0")
            .run("--spring.datasource.url=")
            .close());

    assertThat(output)
        .contains("Failed to configure a DataSource: 'url' attribute is not specified");
  }
}

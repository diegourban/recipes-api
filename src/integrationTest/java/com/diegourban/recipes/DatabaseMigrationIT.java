package com.diegourban.recipes;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;

@IntegrationTest
class DatabaseMigrationIT {

  @Autowired JdbcClient jdbc;

  @Test
  void liquibaseAppliesTheChangelogOnStartup() {
    var tags =
        jdbc.sql("select tag from databasechangelog where tag is not null")
            .query(String.class)
            .list();

    assertThat(tags).contains("baseline");
  }

  @Test
  void sampleRecipesAreNotLoadedOutsideTheDemoContext() {
    var sampleRows =
        jdbc.sql("select count(*) from databasechangelog where contexts like '%demo%'")
            .query(Long.class)
            .single();

    assertThat(sampleRows).isZero();
  }
}

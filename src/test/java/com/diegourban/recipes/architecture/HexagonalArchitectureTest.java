package com.diegourban.recipes.architecture;

import static com.tngtech.archunit.base.DescribedPredicate.alwaysTrue;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.onionArchitecture;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

@AnalyzeClasses(
    packages = "com.diegourban.recipes",
    importOptions = ImportOption.DoNotIncludeTests.class)
class HexagonalArchitectureTest {

  private static final String CONFIG = "com.diegourban.recipes.config..";
  private static final String DOMAIN = "com.diegourban.recipes.domain..";
  private static final String APPLICATION = "com.diegourban.recipes.application..";
  private static final String WEB_ADAPTER = "com.diegourban.recipes.adapter.in.web..";
  private static final String PERSISTENCE_ADAPTER =
      "com.diegourban.recipes.adapter.out.persistence..";
  private static final String GENERATED_API = "com.diegourban.recipes.adapter.in.web.api..";
  private static final String GENERATED_MODEL = "com.diegourban.recipes.adapter.in.web.model..";

  @ArchTest
  static final ArchRule hexagonalLayersAreRespected =
      onionArchitecture()
          .domainModels(DOMAIN)
          .applicationServices(APPLICATION)
          .adapter("web", WEB_ADAPTER)
          .adapter("persistence", PERSISTENCE_ADAPTER)
          // Wiring sits outside the layers and may construct anything (ADR 0001).
          .ignoreDependency(resideInAPackage(CONFIG), alwaysTrue())
          .withOptionalLayers(true);

  @ArchTest
  static final ArchRule domainDependsOnlyOnItselfAndTheJdk =
      classes()
          .that()
          .resideInAPackage(DOMAIN)
          .should()
          .onlyDependOnClassesThat()
          .resideInAnyPackage(DOMAIN, "java..")
          .allowEmptyShould(true);

  @ArchTest
  static final ArchRule applicationDependsOnlyOnDomain =
      classes()
          .that()
          .resideInAPackage(APPLICATION)
          .should()
          .onlyDependOnClassesThat()
          .resideInAnyPackage(APPLICATION, DOMAIN, "java..")
          .allowEmptyShould(true);

  @ArchTest
  static final ArchRule generatedApiStaysInTheWebAdapter =
      noClasses()
          .that()
          .resideOutsideOfPackage(WEB_ADAPTER)
          .should()
          .dependOnClassesThat()
          .resideInAnyPackage(GENERATED_API, GENERATED_MODEL)
          .allowEmptyShould(true);

  @ArchTest
  static final ArchRule jpaIsOnlyUsedByThePersistenceAdapter =
      noClasses()
          .that()
          .resideOutsideOfPackage(PERSISTENCE_ADAPTER)
          .should()
          .dependOnClassesThat()
          .resideInAPackage("jakarta.persistence..")
          .allowEmptyShould(true);
}

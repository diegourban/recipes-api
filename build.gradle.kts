plugins {
    java
    jacoco
    alias(libs.plugins.spring.boot)
    alias(libs.plugins.spring.dependency.management)
    alias(libs.plugins.openapi.generator)
    alias(libs.plugins.spotless)
    alias(libs.plugins.git.properties)
}

group = "com.diegourban"
version = "0.1.0-SNAPSHOT"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

repositories {
    mavenCentral()
}

// --- API contract: code generated from the hand-written OpenAPI spec ---------------------------

val openApiSpec = layout.projectDirectory.file("src/main/resources/static/openapi/recipes-api.yaml")
val openApiOutput = layout.buildDirectory.dir("generated/openapi")
val generatedPackages = listOf("com/diegourban/recipes/adapter/in/web/api/**", "com/diegourban/recipes/adapter/in/web/model/**")

openApiGenerate {
    generatorName = "spring"
    inputSpec = openApiSpec
    outputDir = openApiOutput
    apiPackage = "com.diegourban.recipes.adapter.in.web.api"
    modelPackage = "com.diegourban.recipes.adapter.in.web.model"
    modelNameSuffix = "Dto"
    // RFC 9457 errors use Spring's native ProblemDetail instead of a generated duplicate.
    schemaMappings = mapOf("Problem" to "org.springframework.http.ProblemDetail")
    configOptions = mapOf(
        "interfaceOnly" to "true",
        "skipDefaultInterface" to "true",
        "useTags" to "true",
        // The domain is the single place limits are enforced, after trimming; the contract documents them.
        "useBeanValidation" to "false",
        "useSpringBoot4" to "true",
        "useSpringBoot3" to "false",
        "useJackson3" to "true",
        "documentationProvider" to "none",
        "annotationLibrary" to "none",
        // jackson-databind-nullable is built against a newer Jackson 3 than Spring Boot manages.
        "openApiNullable" to "false",
        // Optional fields that are absent are omitted from responses, as the contract says.
        "generateJsonIncludeAnnotations" to "true",
        "generateJsonSetterNullsAnnotations" to "false",
    )
}

sourceSets {
    main {
        java.srcDir(openApiOutput.map { it.dir("src/main/java") })
    }
}

tasks.compileJava {
    dependsOn(tasks.openApiGenerate)
}

// --- Dependencies -----------------------------------------------------------------------------

dependencies {
    implementation(libs.spring.boot.starter.webmvc)
    implementation(libs.spring.boot.starter.data.jpa)
    implementation(libs.spring.boot.starter.liquibase)
    implementation(libs.spring.boot.starter.actuator)
    implementation(libs.springdoc.webmvc.ui)
    runtimeOnly(libs.micrometer.registry.prometheus)
    runtimeOnly(libs.postgresql)
    developmentOnly(libs.spring.boot.docker.compose)
}

// --- Test suites: fast unit tests and Docker-backed integration tests -------------------------

testing {
    suites {
        named<JvmTestSuite>("test") {
            useJUnitJupiter()
            dependencies {
                implementation(libs.spring.boot.starter.test)
                implementation(libs.archunit.junit5)
            }
        }

        register<JvmTestSuite>("integrationTest") {
            useJUnitJupiter()
            sources {
                compileClasspath += sourceSets.main.get().output
                runtimeClasspath += sourceSets.main.get().output
            }
            dependencies {
                implementation(libs.spring.boot.starter.test)
                implementation(libs.spring.boot.testcontainers)
                implementation(libs.spring.boot.resttestclient)
                implementation(libs.spring.boot.restclient)
                implementation(libs.testcontainers.junit.jupiter)
                implementation(libs.testcontainers.postgresql)
            }
            targets.all {
                testTask.configure { shouldRunAfter(tasks.test) }
            }
        }
    }
}

// Integration tests run against the full application classpath.
configurations["integrationTestImplementation"].extendsFrom(configurations.implementation.get())
configurations["integrationTestRuntimeOnly"].extendsFrom(configurations.runtimeOnly.get())

// --- Coverage: merged unit + integration report, with a gate --------------------------------

val coverageClasses = sourceSets.main.get().output.classesDirs.asFileTree.matching {
    exclude(generatedPackages)
    exclude("com/diegourban/recipes/RecipesApiApplication*")
}
val coverageData = files(
    layout.buildDirectory.file("jacoco/test.exec"),
    layout.buildDirectory.file("jacoco/integrationTest.exec"),
)

tasks.jacocoTestReport {
    dependsOn(tasks.test, tasks.named("integrationTest"))
    executionData.setFrom(coverageData)
    classDirectories.setFrom(coverageClasses)
    reports {
        xml.required = true
        html.required = true
    }
}

tasks.jacocoTestCoverageVerification {
    dependsOn(tasks.test, tasks.named("integrationTest"))
    executionData.setFrom(coverageData)
    classDirectories.setFrom(coverageClasses)
    violationRules {
        rule {
            limit {
                counter = "LINE"
                minimum = "0.80".toBigDecimal()
            }
        }
    }
}

tasks.check {
    dependsOn(tasks.named("integrationTest"), tasks.jacocoTestReport, tasks.jacocoTestCoverageVerification)
}

// --- Formatting -------------------------------------------------------------------------------

spotless {
    java {
        target("src/**/*.java")
        googleJavaFormat()
    }
}

// --- Packaging and build metadata -------------------------------------------------------------

springBoot {
    buildInfo()
}

gitProperties {
    // Docker builds run without the .git directory.
    failOnNoGitDirectory = false
}

tasks.bootJar {
    archiveFileName = "recipes-api.jar"
}

tasks.jar {
    enabled = false
}

tasks.bootRun {
    systemProperty("spring.profiles.active", "local")
}

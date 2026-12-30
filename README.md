# recipes-api

A REST API for managing a shared collection of recipes: add, update, remove and fetch
recipes, and search them by whether they are vegetarian, number of servings, included or excluded
ingredients, and text in the instructions.

## Prerequisites

- **JDK 25** (to build and run with Gradle). The Gradle wrapper is included, so no separate Gradle
  install is needed.
- **Docker**, for the local database and the integration tests (Testcontainers). Docker alone is enough
  to run the application without a JDK.

## Running the application

**With a JDK.** PostgreSQL is started automatically from `compose.yaml`:

```shell
./gradlew bootRun
```

**With Docker only.** This builds the image and runs it together with PostgreSQL:

```shell
docker compose --profile app up --build
```

The first run downloads Gradle, the dependencies and the container images, so allow a few minutes;
later runs start in seconds.

The application listens on <http://localhost:8080>. Both ways load eight sample Recipes, so the
example searches below return something straight away. Integration tests and other environments
start empty.

### Example searches

The three example searches from the brief, against the sample Recipes:

```shell
# All vegetarian recipes
curl 'localhost:8080/recipes?vegetarian=true'
# → Greek salad, Patatas bravas, Potato leek soup, Roasted vegetable lasagne

# Recipes that can serve 4 persons and have "potatoes" as an ingredient
curl 'localhost:8080/recipes?servings=4&includeIngredient=potatoes'
# → Cottage pie, Potato leek soup, Smoked salmon and potato gratin
#   (not Patatas bravas, which serves 2)

# Recipes without "salmon" as an ingredient that have "oven" in the instructions
curl 'localhost:8080/recipes?excludeIngredient=salmon&instructions=oven'
# → Cottage pie, Roasted vegetable lasagne
#   (not Salmon traybake or the gratin, which use salmon)
```

Every criterion sent must hold. Leave them all out to list every Recipe.

### Configuration

| Variable                     | Example                                     |
|------------------------------|---------------------------------------------|
| `SPRING_DATASOURCE_URL`      | `jdbc:postgresql://localhost:5432/recipes`  |
| `SPRING_DATASOURCE_USERNAME` | `recipes`                                   |
| `SPRING_DATASOURCE_PASSWORD` | `recipes`                                   |

All three are required; without them the application refuses to start rather than guessing. Both
ways of running it above set them for you (the `local` profile and `compose.yaml`).

Logs are structured JSON (ECS) by default. `bootRun` activates the `local` profile, which switches to
plain console logs.

## API documentation

- Swagger UI: <http://localhost:8080/swagger-ui/index.html>
- OpenAPI contract: <http://localhost:8080/openapi/recipes-api.yaml> (source in
  `src/main/resources/static/openapi/recipes-api.yaml`)

### Endpoints

| Method   | Path            | Purpose                                                                                     |
|----------|-----------------|---------------------------------------------------------------------------------------------|
| `GET`    | `/recipes`      | List and search Recipes, sorted by name. Criteria: `vegetarian`, `servings` (exact, 1–100), `includeIngredient` / `excludeIngredient` (repeatable), `instructions`. `page` (from 0) and `size` (1–100, default 20). |
| `POST`   | `/recipes`      | Add a Recipe. `201` with `Location` and `ETag`; `409` if the name is taken (ignoring case). |
| `GET`    | `/recipes/{id}` | Fetch a Recipe. `200` with `ETag`, or `404`.                                                |
| `PUT`    | `/recipes/{id}` | Replace a Recipe whole. `200` with the new `ETag`; `404`, `409` or `412`.                   |
| `DELETE` | `/recipes/{id}` | Remove a Recipe and its Ingredients. `204`, `404` or `412`.                                 |

```shell
curl -i localhost:8080/recipes -H 'Content-Type: application/json' -d '{
  "name": "Potato leek soup",
  "vegetarian": true,
  "servings": 4,
  "ingredients": [{"name": "potatoes", "quantity": "500 g"}, {"name": "leek"}],
  "instructions": "Sweat the leek, add the potatoes and stock, simmer and blend."
}'
```

Search criteria combine with AND. Ingredient terms match part of an Ingredient's name, ignoring
case, so `includeIngredient=potato` finds Recipes with "Baby Potatoes" and `excludeIngredient=salmon`
leaves out Recipes with "smoked salmon". Every included term must be present. Repeat a parameter for
several terms; a comma is part of a term, and `%`, `_` and `\` are literal. Terms of one or two
characters work too, but can't use the search index, so they check every Ingredient name. `instructions=oven`
works the same way on the Instructions text, matching "Preheat the OVEN" and "an ovenproof dish";
it takes 3 to 200 characters.

`PUT` and `DELETE` accept an optional `If-Match` header with the `ETag` last seen. If the Recipe has
changed since, the request fails with `412` instead of overwriting or removing someone else's change.

Text is trimmed before validation. Invalid requests get a `400` listing every invalid field in an
`errors` extension.

The API is **contract-first**: the OpenAPI document is written by hand and the Spring interfaces are
generated from it at build time. All errors use RFC 9457 Problem Details (`application/problem+json`).

## Testing

```shell
./gradlew test             # unit and architecture tests (no Docker needed)
./gradlew integrationTest  # full application over HTTP against PostgreSQL in Testcontainers
./gradlew build            # everything: formatting, both test suites, coverage gate
```

- **Unit tests** (`src/test`) run without Spring or Docker. They include ArchUnit rules that enforce
  the package boundaries.
- **Integration tests** (`src/integrationTest`) start the whole application on a random port against a
  real PostgreSQL and verify it over HTTP and against the database.
- **Quality gates** in `build`: google-java-format via Spotless (`./gradlew spotlessApply` fixes
  formatting), and a JaCoCo line-coverage minimum of 80% across both suites (report in
  `build/reports/jacoco`).

CI (GitHub Actions) runs `./gradlew build` and builds the container image on every push and pull
request. The PostgreSQL image used by the integration tests is pinned in `TestcontainersConfiguration`;
bump it together with `compose.yaml`.

## Architecture

Java 25, Spring Boot 4, Spring Data JPA, PostgreSQL, Liquibase, Gradle.

```
com.diegourban.recipes
├── domain                    business model and rules (plain Java)
├── application               use cases and ports
└── adapter
    ├── in.web                HTTP: controllers implementing the generated API, error handling
    └── out.persistence       JPA entities, repositories, mapping to the domain
```

Dependencies point inwards. Adapters depend on the application and domain layers, never the reverse,
and never on each other.

The main decisions and the alternatives considered are recorded as Architecture Decision Records:

1. [Hexagonal packages in a single module, enforced by ArchUnit](docs/adr/0001-hexagonal-packages-in-a-single-module.md)
2. [Contract-first OpenAPI with generated interfaces](docs/adr/0002-contract-first-openapi.md)
3. [PostgreSQL with Liquibase migrations](docs/adr/0003-postgresql-with-liquibase.md)
4. [One shared Recipe collection, no authentication](docs/adr/0004-shared-collection-without-authentication.md)
5. [JPA entities kept separate from the domain model](docs/adr/0005-jpa-entities-separate-from-domain.md)
6. [Internal sequence key, public UUID identity](docs/adr/0006-internal-sequence-key-public-uuid.md)

Domain terms are defined in the [glossary](GLOSSARY.md).

## Operational endpoints

These are served on a separate management port, <http://localhost:8081>, so the API port (8080)
exposes only the API. For example: `curl localhost:8081/actuator/health`.

| Endpoint                         | Purpose                                     |
|----------------------------------|---------------------------------------------|
| `/actuator/health`               | Overall health                              |
| `/actuator/health/liveness`      | Liveness probe                              |
| `/actuator/health/readiness`     | Readiness probe                             |
| `/actuator/info`                 | Build details of the running version, plus git details when run from source |
| `/actuator/prometheus`           | Metrics in Prometheus format                |

No other actuator endpoints are exposed. The application shuts down gracefully, handles requests on
virtual threads, and the container image runs as a non-root user.

## To-do and considerations

- **Servings match exactly.** "Recipes that can serve 4 persons" is read as Recipes written for exactly
  4 Servings, the most literal reading. A range (`minServings` / `maxServings`) would suit "can serve at
  least 4" if that's the intent.
- **Ingredient and instructions search match part of the text, ignoring case.** Excluding "salmon" also
  leaves out "smoked salmon", and "oven" finds "ovenproof". There's no stemming, so "potato" finds
  "potatoes" but "potatoes" doesn't find "potato".
- **One shared collection, no users.** The brief says "their favourite recipes" but asks for no identity,
  so every stored Recipe is a favourite and anyone can change any Recipe (see
  [ADR 0004](docs/adr/0004-shared-collection-without-authentication.md)).
- **Updates replace the whole Recipe.** `PUT` only, no `PATCH`; `If-Match` with the `ETag` guards
  against overwriting someone else's change.

Considered but not done, roughly by priority:

1. **Authentication and per-user Recipes.** An OAuth2 resource server, an owner on each Recipe, and every
   query scoped to the caller.
2. **Reject unknown query parameters and body fields.** Today a misspelt criterion such as
   `vegeterian=true` is ignored, so the search silently returns everything.
3. **Request correlation.** A request id in every log line and Problem Details body, plus an access log.
4. **Supply-chain checks.** Automated dependency updates (Dependabot or Renovate) for Gradle, GitHub
   Actions and the container images; CI actions and base images pinned by digest; and a dependency and
   image vulnerability scan in the pipeline.
5. **Rate limiting and a CORS policy**, normally at the gateway in front of the service.
6. **Richer search.** PostgreSQL full-text search for word stemming, client-chosen sorting, and cursor
   pagination if the collection grows large.
7. **Structured quantities.** An amount and a unit per Ingredient would allow scaling a Recipe to a
   different number of Servings.
8. **Housekeeping.** PostgreSQL 19 (bump `compose.yaml` and the test container together), a Gradle plugin
   deprecation warning, and shared helpers for the integration tests.

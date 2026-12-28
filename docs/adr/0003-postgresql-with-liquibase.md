# PostgreSQL with Liquibase migrations

Recipes are stored in PostgreSQL, with the schema managed by versioned Liquibase changesets applied on
startup. Hibernate only validates the schema and never changes it. Integration tests run against real
PostgreSQL through Testcontainers, and local development uses the same image through Docker Compose.

## Considered Options

- **H2 in memory**: zero setup, but its SQL dialect and behaviour differ from production. Searching
  instruction text and filtering on ingredients are exactly where those differences show up, so tests
  passing on H2 would prove little.
- **Flyway**: just as capable for this use. Liquibase was chosen for its database-agnostic changesets
  with rollback support and its wide adoption in enterprise Java. Postgres-specific DDL can still be
  written as a formatted-SQL changeset where it is clearer.

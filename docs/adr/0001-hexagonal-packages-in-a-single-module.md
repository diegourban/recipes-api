# Hexagonal packages in a single module, enforced by ArchUnit

The code is split into `domain`, `application`, `adapter.in.web` and `adapter.out.persistence` packages
inside one Gradle module, and ArchUnit tests fail the build if a dependency points the wrong way. The
domain stays free of Spring, JPA and web types, so business rules (filtering, validation) are testable
with plain unit tests and the HTTP and database details can change without touching them.

## Considered Options

- **Layered (controller / service / repository)**: less structure, but nothing stops JPA entities and
  web DTOs leaking into business logic, which is the usual way such services decay.
- **One Gradle module per ring**: the compiler enforces the boundaries, but it is a lot of build
  ceremony for a service with a single aggregate. ArchUnit gives the same guarantee at test time.

## Consequences

- The application layer has no Spring dependency, so it cannot declare `@Transactional`. Transactions
  live in the persistence adapter, one per repository-port call. No use case needs more than one write
  to be atomic, and the gap between reading and writing is covered by optimistic locking and unique
  constraints. Do not "fix" this by annotating use cases.
- Use cases are wired as beans in a `config` package outside the layers.

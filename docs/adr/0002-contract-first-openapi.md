# Contract-first OpenAPI with generated interfaces

The REST API is defined in a hand-written OpenAPI document that ships with the application. The build
generates Spring interfaces and models from it (openapi-generator, `interfaceOnly`), and controllers
implement those interfaces, so the implementation cannot drift from the documented contract. Swagger UI
serves the same document as-is rather than one introspected from the code.

## Considered Options

- **Code-first (springdoc annotations)**: less build plumbing, and the generated spec is always in sync
  with the code. But the contract becomes a by-product of the implementation, and API design reviews
  happen in Java instead of in the document consumers actually read.

## Consequences

- Generated code lives only in the build directory and is confined to the web adapter (enforced by
  ArchUnit). It is excluded from formatting and coverage.
- RFC 9457 errors are described as a `Problem` schema in the contract but mapped to Spring's
  `ProblemDetail` rather than generated, so there is one error type at runtime.

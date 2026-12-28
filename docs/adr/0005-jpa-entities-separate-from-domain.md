# JPA entities kept separate from the domain model

Persistence uses Spring Data JPA, but the JPA entities live only in the persistence adapter and are
mapped by hand to plain domain types. That costs a mapper per aggregate. In return, the domain's shape
isn't dictated by JPA (no no-args constructors, mutable fields or lazy-loading proxies), the hexagonal
rule in ADR 0001 holds, and the persistence model can be tuned (indexes, fetch strategy, denormalised
search columns) without changing domain code. MapStruct was not used: with one aggregate, explicit
mappers are easier to read and test than generated ones.

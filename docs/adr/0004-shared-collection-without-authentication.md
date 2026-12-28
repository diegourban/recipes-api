# One shared Recipe collection, no authentication

The service manages a single shared collection of Recipes. It has no authentication, no authorisation
and no per-user ownership. The brief does not ask for identity, and a half-built security model is
worse than an explicit boundary. In a real deployment this service would sit behind an API gateway or
identity provider. Adding per-user ownership later means a Spring Security resource server, an owner on
each Recipe, and scoping every query by owner.

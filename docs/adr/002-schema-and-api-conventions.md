# ADR 002: Schema migrations and API conventions

**Status:** accepted

## Context

Hibernate created and changed tables on its own (`ddl-auto: update`). A schema change was invisible in review, could not be rolled forward on purpose, and silently differed between machines. Errors came back in three different shapes, and two endpoints returned JPA entities directly, so an internal column change was a public API change.

## Decision

1. **Flyway owns the schema.**
   - Each service with a database has `src/main/resources/db/migration`, starting with `V1__baseline.sql`, written to match the entities.
   - Hibernate only checks the schema (`ddl-auto: validate`) and the service refuses to start if they disagree.
   - Every change is a new `V<n>__<what>.sql` file. Applied files are never edited.
   - `baseline-on-migrate: true` adopts databases that Hibernate created before this change, as version 1.
2. **One error format:** RFC 7807 `application/problem+json` everywhere, including 401/403 from the security filters.
   - Fields are `type`, `title`, `status`, `detail` and a stable `code` that clients switch on: `validation_failed`, `not_found`, `forbidden`, `unauthorized`, `bad_request`, `conflict`, `invalid_credentials`, `internal_error`.
   - Validation errors add `errors: [{field, message}]`.
   - `traceId` is added when tracing is on (Phase 7).
   - A 500 never includes the exception message; the detail is in the log.
3. **DTOs at the edge.** Controllers return records, never entities.
4. **Versioned paths.** Everything is under `/api/v1`. A breaking change gets `/api/v2` next to it, so old clients keep working while they move.
5. **OpenAPI per service** (springdoc): `/v3/api-docs` and `/swagger-ui.html`. These are open in each service's security config. The gateway does not route them, so they are reachable only inside the network.

## Consequences

- The migrations are tested: a Testcontainers test per service runs them on a real PostgreSQL and makes Hibernate validate every entity against the result.
- Developers write SQL for schema changes. That is intended: the SQL is what runs in production.
- Clients must read `code` instead of matching error text.

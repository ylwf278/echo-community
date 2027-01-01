# Echo Community

A Spring Boot modular monolith for a read-heavy content community. The current prototype covers post/comment APIs, idempotent likes, a Caffeine L1 + Redis L2 cache, logical expiration with mutex rebuild, weighted hot ranking, and Aho-Corasick content matching.

## Architecture

```text
HTTP -> Spring MVC controllers -> application services -> MyBatis-Plus -> MySQL
                                      |
                                      +-> post detail: Caffeine L1 -> Redis L2
                                      +-> hot ranking: Redis ZSet
                                      +-> moderation: Aho-Corasick automaton
```

The test profile uses H2 and in-memory cache/ranking gateways. The runtime adapters target MySQL and Redis; a passing test-profile run alone does not imply the full MySQL stack was exercised.

## Run

```bash
docker compose up -d
mvn spring-boot:run
```

The development identity defaults to user `1`. Set `X-User-Id` to use another seeded user; this is not production authentication.

## Test

H2/in-memory acceptance tests:

```bash
mvn test '-Dtest=PostControllerIntegrationTest,PostCacheServiceTest,CacheValueTest,AcSensitiveWordFilterTest,HotRankServiceTest' '-Dspring.profiles.active=test'
```

Embedded Redis integration tests:

```bash
mvn test '-Dtest=RealRedisCacheIntegrationTest'
```

The December 18, 2026 GitHub Actions run reported 9 H2/in-memory acceptance tests and 3 embedded Redis integration tests passed. The historical full MySQL/Redis smoke is recorded separately and was not rerun by that CI job.

## Scope and limitations

This is a personal software project and engineering practice, not paid client delivery or a production system operated for a customer.

- Redis unlock currently uses get-compare-delete, not an atomic Lua compare-and-delete.
- Async rebuild uses the shared CompletableFuture pool without a dedicated bounded executor, queue limit, retry policy, or observability.
- Cache invalidation and rank increments are triggered inside the write transaction before commit; transaction-atomic side effects are not claimed.
- The home-list path still performs per-post stat and author lookups.
- No message queue, full-text search, production traffic, QPS/P99, high availability, or multi-region operation is claimed.

Docker Compose and local application configuration contain development-only credentials. Do not reuse them in a deployed environment.

See [docs/SPEC.md](docs/SPEC.md) and [docs/PROVENANCE.md](docs/PROVENANCE.md).

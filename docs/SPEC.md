# Echo Community — L2 Specification

Status: L2 prototype, 2026-08-19

## Goal

Provide a small, reproducible Spring Boot backend for a read-heavy content
community, built level by level so every capability has its own acceptance
tests. The project proves the implemented CRUD, caching, ranking and
moderation paths; it does not claim internet scale or production load.

## Implemented Boundary

- Spring Boot 3.3.5 with Java 17, MyBatis-Plus persistence.
- L0: post creation, post detail, home list, comments, idempotent likes,
  view counting, and basic sensitive-content moderation.
- L1: distributed cache-aside boundary (`CacheGateway`) with null-safe
  values, plus cache invalidation on post writes.
- L2: Caffeine L1 + Redis L2 two-level post cache with logical expiration,
  mutex rebuild of expired entries, weighted hot ranking over a Redis
  ZSet-compatible gateway, and an Aho-Corasick sensitive-word filter.
- Test profile uses H2 and in-memory cache/ranking gateways; the runtime
  profile uses MySQL and Redis. Tests stay deterministic while the real
  adapters remain available for local integration.

## Public Interface

| Method | Path | Behavior |
|---|---|---|
| `POST` | `/api/posts` | Create a post; `201` with `postId`, `422` when content is rejected |
| `GET` | `/api/posts/{postId}` | Post detail (cached), increments view count and rank |
| `GET` | `/api/posts?pageNo=1&pageSize=20` | Paginated home list of published posts |
| `POST` | `/api/posts/{postId}/comments` | Add a comment and evict the post cache |
| `GET` | `/api/posts/{postId}/comments` | List comments for a post |
| `POST` | `/api/posts/{postId}/like` | Idempotent like; `200` with `liked: true/false` |
| `GET` | `/api/rank/hot?limit=20` | Top posts by weighted score |

## L2 Acceptance

- `mvn test '-Dspring.profiles.active=test'` passes all 6 tests.
- `docker compose up` starts MySQL 8.4 and Redis 7.4; `mvn spring-boot:run`
  runs the runtime adapters locally.
- No API key or non-local credential is required.
- Docs and evidence contain no production, customer, QPS, P99 or
  availability claim.

## Known Limits (registered, not claimed)

- Cache invalidation and rank increments run inside the write transaction
  (side effects before commit; rollback does not revert them).
- Redis unlock is a non-atomic get-compare-delete, not a Lua compare-and-delete.
- Home list maps each post to per-post stat and author lookups (N+1).
- View counting increments on every read and is not deduplicated.

## Explicitly Out Of Scope

Message queues, full-text search, transactional atomicity of cache/rank side
effects, atomic Redis unlock, list N+1 elimination, message-driven
consistency, horizontal scaling, multi-tenant security, production deployment
and measured performance.

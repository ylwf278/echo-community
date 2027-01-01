# Provenance

## Project classification

This repository contains a personal Spring Boot backend prototype and engineering practice. It is not evidence of paid customer delivery or a production service.

## Source boundary

- The current source of truth is the code, tests, and dated evidence in this repository.
- The repository contains no customer data, internal documents, or external API keys.
- Docker and local application credentials are development-only defaults. They must not be reused in a deployed environment.

## Verification layers

- The test profile uses H2 and in-memory cache/ranking gateways.
- The embedded Redis integration tests exercise the Redis cache adapter.
- The historical MySQL + Redis smoke is a separate full-stack check and is not rerun by the December 18, 2026 CI job.

See `evidence/verification-20260917/summary.json` for the dated verification boundary.

# ADR-0002: Keep JobDigest as a modular monolith with adapter boundaries

- Status: Accepted (retrospective record of the current design)
- Decision date: 2026-12-14 (documentation date; original implementation decision date is unknown)
- Context/change: Capture the existing architecture and guardrails for future changes.

## Context

The current application runs as one Java process and coordinates source fetching, filtering, persistence, scoring, and notification. The repository has distinct `application`, `domain`, `source`, `integration`, `client`, `config`, and `util` packages, plus architecture tests. There are no independently deployed internal services. Existing guidance favors small interfaces and explicitly avoids speculative frameworks.

This ADR records the observed choice and its present rationale; it does not claim that a historical architecture review occurred on the date above.

## Decision

Keep the current deployable as a modular monolith. `Main` remains a thin bootstrap; `application` coordinates the workflow; `domain` remains independent of I/O; providers and external systems stay behind source/integration adapters; `ApiClient` remains the shared outbound HTTP/JSON client. Use existing interfaces and constructor injection where they improve testability; add new abstractions or split services only to address a demonstrated coupling, deployment, scaling, or security need.

## Alternatives considered

- Split providers, scoring, or notifications into microservices: rejected for now because no independent deployment/scaling or service contract need is established, while it would add operational and network complexity.
- Introduce a DI framework or generic integration platform: rejected because the current composition is small and explicit construction is sufficient.

## Consequences

- Positive: low operational complexity, clear package ownership, and straightforward tests with adapter seams.
- Trade-offs/risks: one process coordinates all work; external calls and workflow changes remain coupled at release/execution time. Keep package boundaries enforced and revisit only with concrete scaling/isolation requirements.
- Verification: `ArchitectureTest` and `ProjectStructureTest` enforce selected objective boundaries; reviewers must assess conventions those tests cannot encode.

## References

- [`docs/architecture.md`](../architecture.md)
- [`AGENTS.md`](../../AGENTS.md)
- `src/test/java/dev/jobdigest/test/ArchitectureTest.java`
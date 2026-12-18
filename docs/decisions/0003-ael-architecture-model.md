# ADR-0003: Adopt AEL as a supplementary architecture model

- Status: Accepted
- Decision date: 2026-12-18
- Context/change: Set up AEL in the JobDigest repository.

## Context

JobDigest already uses a lightweight Markdown workflow for change requirements, acceptance criteria, verification mapping, and durable decisions. Its Java 21/Maven application also has architecture guidance and tests, but these documents do not provide a typed system map for agent orientation.

AEL adds a repository-local architecture model and agent skills without becoming an application dependency. The installed AEL v0.3.0 does not index Java source, so its current checks cannot enforce Java import boundaries or verify Java behavior.

## Decision

Use AEL under `.ael/` as a supplementary, machine-checked description of system intent, package responsibilities, behavior, and decisions. Keep Markdown change specs as the source for feature scope and acceptance-criterion verification; continue to use Maven tests and human review for application behavior and Java architecture. Run `ael check` when the AEL model changes. Do not install hooks or treat AEL results as Java-level enforcement until AEL supports Java indexing.

ADR-0001 remains historical context and its Markdown-first change workflow remains in force. This decision supersedes only its original preference against adding a workflow CLI.

## Alternatives considered

- Keep Markdown only: rejected because a typed system map and agent skills improve structured architecture discovery without replacing existing requirements and tests.
- Replace change specs and verification mapping with AEL: rejected because AEL does not provide this repository's change-specific acceptance-criterion workflow.
- Install commit hooks or CI enforcement immediately: deferred because the current AEL release does not index Java and therefore cannot enforce the repository's Java package boundaries.

## Consequences

- Positive: contributors and agents gain a versioned system map and reusable AEL workflows alongside existing documentation.
- Trade-offs/risks: architecture information may be duplicated; AEL currently validates the specification but does not inspect Java source or run tests.
- Follow-up or verification: review `.ael/` changes and run `ael check`; keep `mvn test` as the application verification baseline and reassess AEL enforcement when Java indexing is supported.

## References

- [AEL system model](../../.ael/system.k)
- [AI-assisted change workflow](../workflow.md)
- [Engineering documentation](../README.md)
- [ADR-0001: Adopt a lightweight spec-driven change workflow](0001-lightweight-change-workflow.md)
- [AEL language support](https://ael.sh/docs/reference/languages)
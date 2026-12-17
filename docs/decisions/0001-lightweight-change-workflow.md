# ADR-0001: Adopt a lightweight spec-driven change workflow

- Status: Accepted
- Decision date: 2026-12-14
- Context/change: Introduce an AI/contributor-facing engineering framework for JobDigest.

## Context

The repository is a small Java 21/Maven scheduled application. It has contributor guidelines, a current feature map, a product backlog with acceptance criteria, and CI tests, but no central architecture/contract/security handbook, formal ADRs, or standard path from requirements to verification. A heavyweight multi-role method or an added command-line framework would add maintenance and ceremony without a demonstrated need.

## Decision

Adopt a custom, Markdown-based workflow inspired by OpenSpec's change-first specification approach. Feature/backlog changes receive a change spec with acceptance criteria and verification mapping; a short design/tasks artifact is used when complexity warrants; consequential durable choices are recorded as ADRs. Use repository code, config, migrations, and workflows as evidence of current behavior. No runtime or build dependency is introduced.

## Alternatives considered

- Install OpenSpec or Spec Kit: useful where a team wants a dedicated CLI and generated workflow, but unnecessary setup/maintenance for this repository's current size; reconsider if change volume/team needs justify it.
- BMAD or GSD: broader role/task lifecycle than this single-process project currently needs; would risk duplicating existing `AGENTS.md`, `BACKLOG.md`, and CI responsibilities.
- Keep only the existing guide: does not provide contract, privacy, flow, ADR, and criterion-to-verification structure requested for contributors and AI agents.

## Consequences

- Positive: versioned, reviewable context; acceptance criteria connect to tests/manual checks; no tool installation required.
- Trade-offs/risks: Markdown can become stale, so reviewers must update references and treat code/config as the evidence source; the workflow depends on disciplined review rather than automation.
- Follow-up: Reassess the choice if the team adopts multiple services, multiple product teams, or needs automated spec validation.

## References

- [`docs/workflow.md`](../workflow.md)
- [`docs/README.md`](../README.md)
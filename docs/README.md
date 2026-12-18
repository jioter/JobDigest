# Engineering documentation

This documentation is the AI/contributor-facing reference for the current JobDigest system and its change process. It distinguishes verified behavior from proposals; `FEATURE_MAP.md` describes what exists, while `BACKLOG.md` describes work that is not implemented yet.

## Start here

| Topic | Reference |
| --- | --- |
| Project structure and dependency boundaries | [`architecture.md`](architecture.md) |
| User, digest, and delivery flows | [`flows.md`](flows.md) |
| Configuration, Java interfaces, database, and external API contracts | [`contracts.md`](contracts.md) |
| Security, sensitive data, and GDPR considerations | [`security-privacy.md`](security-privacy.md) |
| Unit, integration, architecture, and E2E verification | [`testing.md`](testing.md) |
| AI-assisted requirements-to-deployment workflow | [`workflow.md`](workflow.md) |
| Change and ADR templates | [`templates/`](templates/) |
| Architecture decision records | [`decisions/`](decisions/) |

## Source-of-truth order

1. Running code, checked-in configuration, SQL migrations, and CI workflows are the evidence for current implementation.
2. `AGENTS.md` defines contributor constraints. This handbook explains how to apply them and points to the relevant evidence.
3. `FEATURE_MAP.md` is the current product/flow map; `BACKLOG.md` is future intent and acceptance criteria, not a feature inventory.
4. An approved change spec records scope and verification for work in progress. An ADR records a lasting decision, not a substitute for the implementation.

If documentation disagrees with code, do not silently assume either is correct: identify the discrepancy in the change and update the documentation or implementation deliberately.

## System at a glance

JobDigest is a single Java 21/Maven process, run on a schedule or manually by GitHub Actions. It fetches configured vacancy sources, filters and scores new jobs, persists results in Supabase, and sends qualifying notifications to Telegram. Gemini is an optional scoring refinement service within the configured per-run limit. There are no internal microservices or public application API in the current repository.

The project retains a small, repository-specific, OpenSpec-inspired Markdown workflow for requirement/acceptance specs, optional design notes, task/verification mapping, and ADRs. AEL adds a typed system map under `.ael/` and agent guidance under `.agents/skills/`; it complements rather than replaces change specs, Maven tests, or human review. It adds no application runtime/build dependency or hooks. See [ADR-0003](decisions/0003-ael-architecture-model.md) and [the change workflow](workflow.md).
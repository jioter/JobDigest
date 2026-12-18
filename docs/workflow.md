# AI-assisted change workflow

## Decision

Use a lightweight, repository-specific, OpenSpec-inspired Markdown workflow for requirements, acceptance criteria, ADRs, and verification traceability. The project is a small Java application with one process and a small team, so keep artifacts proportionate to change size and usable by humans and AI agents. See [ADR-0001](decisions/0001-lightweight-change-workflow.md) for the original decision and [ADR-0003](decisions/0003-ael-architecture-model.md) for the AEL addition.

AEL supplements this workflow with typed system architecture contracts under `.ael/` and installed agent skills. It does not replace change specs, acceptance-criterion verification, `mvn test`, or human review, and it introduces no application runtime/build dependency. ADR-0001 remains historical context: its Markdown-first decision continues, while its original no-CLI choice is superseded by ADR-0003.

## Lifecycle

```mermaid
flowchart TD
    Intake[Business need or defect] --> Clarify[Clarify scope, current behavior, and non-goals]
    Clarify --> Criteria[Write testable acceptance criteria]
    Criteria --> Spec[Create docs/changes/<slug>/spec.md for a feature/backlog change]
    Spec --> Risk{Architecture, data, security, API, or lasting decision changes?}
    Risk -- Yes --> ADR[Review and record an ADR]
    Risk -- No --> Plan[Map each criterion to verification and task]
    ADR --> Plan
    Plan --> Implement[Implement smallest change and tests]
    Implement --> Verify[Run mapped checks and mvn test]
    Verify --> Review[PR review; update docs and contracts]
    Review --> Merge[Merge to main after required checks]
    Merge --> Execute[Scheduled/manual production digest workflow]
    Execute --> Record[Record outcome and close/archive change spec]
```

### 1. Understand and specify

- Read `AGENTS.md`, this handbook, `FEATURE_MAP.md`, and the relevant code/configuration. Treat code and checked-in configuration as evidence of current behavior.
- For a feature or backlog item, create `docs/changes/<short-kebab-case-name>/spec.md` from [`templates/change-spec.md`](templates/change-spec.md). State user/business outcome, current behavior, scope, explicit non-goals, edge cases, and stable `AC-01`… acceptance criteria.
- For a small isolated bug, the issue itself can serve as the spec if the reproduction/expected behavior and verification are clear; do not create process paperwork for its own sake.
- Do not move an unapproved proposal into “current behavior.” Keep future requirements in `BACKLOG.md` or the change spec until implemented and verified.

### 2. Decide and plan

- Map every acceptance criterion to an automated test, isolated integration/security test, or documented manual review. Include negative cases for security, privacy, authorization, migration, and external-contract changes.
- Add a short `design.md` only when the solution needs meaningful design discussion; include package boundaries, data/contracts, migration, failure semantics, and rollout/rollback.
- Add a `tasks.md` when work has multiple independently verifiable pieces. Keep it short and ordered; each task should point back to criteria.
- Write an ADR for a consequential, durable choice: architecture/dependency direction, persistence/schema/migration, security/privacy/data retention, externally visible contract, or a trade-off likely to guide future work. Routine class/method choices do not need an ADR. Use [`templates/adr.md`](templates/adr.md).

### 3. Implement and verify

- Keep implementation within the approved scope and existing package boundaries. Prefer existing interfaces and shared `ApiClient`; do not introduce new frameworks or abstractions without a demonstrated need.
- Preserve existing behavior outside the change. Add/update tests for meaningful logic and keep test data synthetic.
- Run the exact checks mapped from the criteria, then `mvn test` for application code changes. Never weaken or remove a test just to make the suite pass.
- When changing `.ael/`, run `ael check`. AEL v0.3.0 does not index Java, so its checks do not enforce Java import boundaries or verify Java behavior; use Maven tests and human review for those.
- Update the architecture, flow, contract, security, testing, `FEATURE_MAP.md`, or `BACKLOG.md` references affected by the delivered behavior. Do not mark a criterion complete without recorded verification evidence.

### 4. Review and operate

- Open a PR; the `test` job in `.github/workflows/pr-checks.yml` runs `mvn -B test` with `contents: read` and no production secrets. A separate Dependabot patch auto-merge job has scoped write permissions; review security-sensitive workflow changes separately.
- Production execution currently happens from `main` using `.github/workflows/digest.yml` in environment `prod`, on schedule or by manual dispatch. This workflow runs tests before `mvn -B exec:java`; it is not a service deployment or release-artifact pipeline.
- After a delivered change, record verification/outcome in the PR and close its change spec. Retain the spec as history under `docs/changes/archive/` if it provides durable product context; avoid duplicating the full code diff or turning every task into a permanent parallel spec.
- Repository branch protection and environment restrictions are GitHub settings, not enforced solely by these workflow files; see `README.md` for recommended settings.

## Required outcome for a backlog feature

Before implementation: criteria and scope agreed; each criterion mapped to a verification; unresolved architecture/security/data decisions called out. Before completion: mapped checks run, `mvn test` run for application changes, docs/feature map corrected, and any unverified criterion explicitly reported. This makes the work auditable without requiring all criteria to become automated tests.

## Templates

- [Change spec](templates/change-spec.md)
- [ADR](templates/adr.md)
- [Recorded decisions](decisions/)
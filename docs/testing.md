# Testing and verification strategy

## Current baseline

Run the project suite with Java 21 and Maven:

```bash
mvn test
```

The pull-request workflow `.github/workflows/pr-checks.yml` runs this command without production secrets. The scheduled/manual `.github/workflows/digest.yml` checks its required secrets and files, runs tests, then runs the digest only from `main` in the `prod` environment. No live external API is called by the normal test suite. There is no configured line-coverage percentage gate and no automated end-to-end test today; do not imply otherwise.

## Existing test layers

| Layer | Current evidence | Purpose |
| --- | --- | --- |
| Unit | `AppConfigTest`, `JobTest`, `JobFiltersTest`, `LocalJobScorerTest`, `HybridJobScorerTest`, `GeminiScorerTest`, `TelegramNotifierTest`, and helper tests | Deterministic parsing, validation, filtering, scoring, escaping, and edge behavior |
| Adapter/component | `ApiClientTest`, `RssJobSourceTest`, `SupabaseJobRepositoryTest`, `GeminiScorerTest` use `MockHttpServer` where applicable | HTTP method/path/headers, response handling, request and response mapping without live services |
| Architecture | `ArchitectureTest`, `ProjectStructureTest` | Enforce package dependency boundaries and Java package/path alignment |
| Live integration / E2E | Not present | Requires an explicitly isolated sandbox/manual procedure; normal PR CI does not have credentials |

## How to verify a change

- Add or update JUnit tests under the corresponding `src/test/java/dev/jobdigest/...` package for meaningful logic changes, edge cases, and failure behavior. Keep examples synthetic and deterministic.
- For HTTP/provider/database/model changes, prefer the existing local mock-server seam. Cover successful mapping and relevant negative cases (non-2xx, malformed/invalid payload, timeout/interruption or retry behavior) without calling real services in ordinary CI.
- For package/contract changes, run `mvn test` so architecture and project-structure checks execute alongside functional tests.
- Reserve live service checks for an explicitly authorized sandbox/manual run. Keep them separate from secret-free PR CI; do not use production personal data as a test fixture.
- For user-visible behavior that cannot be safely exercised end-to-end in CI, document a reproducible manual acceptance check and its expected evidence (sanitized output or state, not sensitive content).

## Acceptance-criterion traceability

Before implementing a backlog feature, list every acceptance criterion by stable ID and map it to its verification method. For example:

| Criterion | Verification | Evidence |
| --- | --- | --- |
| `AC-01` | JUnit test / isolated integration check / manual review | Test name, command, or checklist/result |

Every criterion needs a verification path; not every criterion needs an automated test. Use [`templates/change-spec.md`](templates/change-spec.md) for the mapping. If a criterion cannot be verified in the current scope, flag it explicitly rather than silently treating it as met.

## Test-depth guidance

- Trivial labels/wrappers may use a focused manual check; non-trivial algorithms, state transitions, authorization, data migration, idempotency, and external contract changes require automated coverage proportional to risk.
- Privacy/security changes must include negative paths, especially errors and logging. Multi-user authorization needs both database-policy and application/repository tests using the actual privileged-access model.
- E2E scenarios should validate only the true user journey in a sandbox using synthetic accounts/data. For the current scheduled product, a manual `workflow_dispatch` run in a non-production environment is not available by default; do not assume one exists.
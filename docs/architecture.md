# Architecture and project structure

## Current shape

JobDigest is a modular monolith: one scheduled Java process coordinates in-process packages and calls external services. It is not currently split into deployable services, and no internal service-to-service API exists. `Main` is only the process entry point; `application.JobDigestApplication` owns the digest workflow.

```mermaid
flowchart LR
    Trigger[GitHub Actions schedule or manual run] --> Main[Main bootstrap]
    Main --> App[application: JobDigestApplication]
    App --> Config[config: AppConfig and source definitions]
    App --> Sources[source: registry, providers, filters]
    Sources --> Providers[RSS / Greenhouse / Lever / RemoteOK]
    Providers --> Api[client: ApiClient]
    App --> Repo[integration.supabase: JobRepository]
    Repo --> Api
    App --> Scoring[integration: local and hybrid scorer]
    Scoring --> Gemini[integration.gemini: Gemini API]
    Gemini --> Api
    App --> Notify[integration.telegram: Telegram API]
    Notify --> Api
    Repo --> Supabase[(Supabase jobs table)]
```

## Package responsibilities

| Package or artifact | Responsibility and boundary |
| --- | --- |
| `dev.jobdigest.Main` | Starts the application, logs fatal failure, and exits non-zero. Do not put workflow or provider logic here. |
| `application` | Coordinates configuration, fetching/filtering, persistence, scoring, notification, and per-job failure handling. |
| `client` | Shared outbound HTTP and JSON access (`ApiClient`). Do not add a competing general-purpose HTTP stack. |
| `config` | Typed runtime configuration, environment-variable names, defaults, endpoints, and source definitions. |
| `domain` | I/O-independent business records such as `Job` and `JobScore`. |
| `source` | `JobSource` adapters, `JobSourceRegistry`, and vacancy keyword filters. Provider parsing stays here. |
| `integration` | Scoring and service adapters: Gemini, Supabase persistence, and Telegram notification. |
| `util` | Small, reusable, side-effect-free helpers such as JSON, HTML cleanup, and URL encoding. |
| `src/test/java` | Tests mirror the main package tree; cross-cutting architecture checks live under `dev.jobdigest.test`. |
| `sources.json`, `filters.properties` | One provider list and shared selection/filter/scoring configuration; see [`contracts.md`](contracts.md). |

The intended dependency direction is `Main` → `application` → domain/config and adapters as needed. `domain` must not depend on I/O packages. Lower-level packages must not depend on `application`. Objective rules are enforced by `ArchitectureTest`; package/source path consistency is enforced by `ProjectStructureTest`. Judgment calls such as cohesive classes and avoiding speculative abstractions still require review.

## Extension points and constraints

- Add a vacancy provider by implementing `JobSource`, registering it in `JobSourceRegistry`, and adding an entry to the single `sources` array in `sources.json`.
- Prefer constructor injection and existing interfaces (`JobSource`, `JobScorer`, `JobRepository`) where they improve testability or replaceability. Do not add a DI framework for this application without a concrete need.
- Keep provider-, database-, HTTP-, and model-specific representations inside their adapters and map them at boundaries where this reduces coupling. `JobRepository` currently returns Jackson `JsonNode` rows; this is an observed implementation detail, not a prescribed design for new contracts.
- Keep secrets/deployment values in environment variables; shared non-secret endpoints/defaults belong in `config.Constants`.
- Use SLF4J parameterized logging. Never print secrets or CV/vacancy payloads, and do not log routine exception stack traces.
- Preserve existing behavior unless a change explicitly requires otherwise. See [`workflow.md`](workflow.md) for when to write a spec and ADR.

## Automated guardrails

`mvn test` includes unit and architecture tests. Current enforced architecture rules limit `Main` dependencies to bootstrap/platform packages, prevent the domain from depending on application/adapters, prevent lower-level packages from depending on application, and check Java package declarations against source paths. These checks do not prove all design conventions or end-to-end behavior.
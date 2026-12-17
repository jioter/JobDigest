# Agent and contributor guide

## Structure

- `dev.jobdigest.Main` is the process entry point only; keep orchestration in `application`.
- `application` coordinates the end-to-end digest flow and should depend on service interfaces where practical.
- `client` contains shared outbound HTTP and JSON access.
- `config` owns typed configuration, environment-variable names, defaults, endpoints, and shared constants.
- `domain` contains small business records such as `Job` and `JobScore`.
- `source` contains vacancy provider adapters, their registry, and filtering rules.
- `integration` contains Gemini scoring, Supabase persistence, and Telegram notification adapters.
- `util` contains small reusable, side-effect-free helpers.
- Keep tests in the matching package below `src/test/java`.

## Project documentation and change workflow

- Start at [`docs/README.md`](docs/README.md) for the architecture, flow, contract, security/privacy, and testing references.
- For a feature or backlog item, write a change spec and map every acceptance criterion to verification before implementation; use the lightweight workflow in [`docs/workflow.md`](docs/workflow.md).
- Record consequential architecture, persistence, security/privacy, or external-contract decisions as ADRs using [`docs/templates/adr.md`](docs/templates/adr.md). Do not create an ADR for routine implementation details.
- Treat `FEATURE_MAP.md` as current behavior and `BACKLOG.md` as proposed behavior; never describe planned capabilities as already implemented.

## Refactoring and code conventions

- Keep `Main` as a thin process entry point and `application` as the workflow coordinator; keep `domain` independent of I/O and external-system details inside `source`/`integration` adapters.
- Keep provider, database, HTTP, and model-specific representations inside their adapters; map them to domain or application data at the boundary when doing so simplifies callers.
- Prefer constructor injection and existing service interfaces where they make orchestration easier to test or implementations replaceable; avoid introducing a DI framework for this small application.
- Use design patterns to solve observed variation: `JobSource` plus `JobSourceRegistry` already supports interchangeable providers. Add a factory, strategy, decorator, or extra interface only when it removes real branching/coupling or supports a real second implementation.
- Prefer clear names and cohesive, single-purpose classes/methods; keep provider-specific parsing out of the application flow, and avoid one-use types or helpers without a clear responsibility or testing benefit.
- Add a new vacancy source by implementing `JobSource`, registering it in `JobSourceRegistry`, and adding its configuration entry to the single `sources` array in `sources.json`.
- Keep secrets and deployment-specific values in environment variables. Put non-secret shared defaults and API endpoints in `config.Constants`.
- Reuse `ApiClient` for HTTP and JSON operations; do not create a second general-purpose HTTP stack.
- Use SLF4J parameterized logging. Do not write directly to stdout/stderr, log exception stack traces for routine failures, or include credentials in logs.
- Keep abstractions as small as needed; avoid speculative frameworks and duplicate helpers.
- Preserve existing behavior unless a change is part of the task, and cover meaningful logic changes with JUnit tests.
- Before implementing a backlog feature, map each relevant acceptance criterion to a verification step (automated test, integration/security check, or documented manual review). Keep implementation within that scope; before completion, run each verification and report any unmet or unverified criterion. Not every criterion needs an automated test.
- Run `mvn test` before submitting application changes. Do not weaken or remove tests to make a build pass.

## Automated architecture checks

- The pull-request workflow runs `mvn test`, including checks that limit `Main` dependencies to the application, logging, and JDK packages; prevent domain and lower-level packages from depending on `application`; and keep Java package declarations aligned with their source paths.
- These checks cover objective architectural boundaries; judgment-based conventions in this guide still require review.

## Configuration and sensitive data

- Never commit CV content, API keys, bot tokens, or service credentials.
- `CV_TEXT` and API credentials are required environment variables; optional runtime overrides are listed in `README.md`.
- Keep provider definitions together in `sources.json`; do not recreate provider-specific top-level lists.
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

## Refactoring and code conventions

- Prefer clear names and small single-purpose classes; keep provider-specific parsing out of the application flow.
- Add a new vacancy source by implementing `JobSource`, registering it in `JobSourceRegistry`, and adding its configuration entry to the single `sources` array in `sources.json`.
- Keep secrets and deployment-specific values in environment variables. Put non-secret shared defaults and API endpoints in `config.Constants`.
- Reuse `ApiClient` for HTTP and JSON operations; do not create a second general-purpose HTTP stack.
- Use SLF4J parameterized logging. Do not write directly to stdout/stderr, log exception stack traces for routine failures, or include credentials in logs.
- Keep methods and abstractions as small as needed; avoid speculative frameworks and duplicate helpers.
- Preserve existing behavior unless a change is part of the task, and cover meaningful logic changes with JUnit tests.
- Run `mvn test` before submitting application changes. Do not weaken or remove tests to make a build pass.

## Configuration and sensitive data

- Never commit CV content, API keys, bot tokens, or service credentials.
- `CV_TEXT` and API credentials are required environment variables; optional runtime overrides are listed in `README.md`.
- Keep provider definitions together in `sources.json`; do not recreate provider-specific top-level lists.
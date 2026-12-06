# Feature map

## Vacancy digest flow

1. `config.AppConfig` loads `sources.json`, scoring settings, candidate CV text, credentials, and optional runtime overrides.
2. `source.JobSourceRegistry` dispatches each enabled source entry to its provider adapter (`RssJobSource`, `GreenhouseJobSource`, `LeverJobSource`, or `RemoteOkJobSource`).
3. `source.JobFilters` applies configured include terms and title exclusions.
4. `integration.SupabaseJobRepository` inserts new vacancies and retrieves unscored rows.
5. `integration.GeminiScorer` scores a batch and validates returned vacancy IDs and scores.
6. `integration.TelegramNotifier` formats and sends notifications above `minScore`; the repository stores each score and notification state.
7. `application.JobDigestApplication` coordinates the flow; `Main` only starts it and reports fatal failures.

## Main components

| Package/file | Responsibility |
| --- | --- |
| `application` | Digest orchestration and error handling. |
| `client.ApiClient` | Shared HTTP client, timeouts, response handling, and JSON parsing. |
| `config` | Typed runtime configuration, source definitions, environment-variable names, API endpoints, and defaults. |
| `domain` | Vacancy and scoring data records. |
| `source` | Provider-specific vacancy fetching, registry, and keyword filtering. |
| `integration` | Gemini scoring, Supabase storage, and Telegram messages. |
| `util` | Shared JSON and HTML-to-text helpers. |
| `sources.json` | Single list of enabled/disabled vacancy providers plus filtering/scoring settings. |

## Tests

Unit tests cover source configuration, vacancy identity, keyword filtering, HTML cleanup, Gemini result validation, and Telegram HTML escaping. They do not call live external APIs; add isolated HTTP integration tests if provider request/response behavior needs to be validated.
# Feature map

## Vacancy digest flow

1. `config.AppConfig` loads provider/scoring settings from `sources.json`, keyword filters from `filters.properties`, candidate CV text, credentials, and optional runtime overrides.
2. `source.JobSourceRegistry` dispatches each enabled source entry to its provider adapter (`RssJobSource`, `GreenhouseJobSource`, `LeverJobSource`, or `RemoteOkJobSource`).
3. `source.JobFilters` applies configured include terms and title exclusions.
4. `integration.supabase.SupabaseJobRepository` inserts new vacancies and retrieves unscored rows.
5. `integration.LocalJobScorer` estimates skill overlap for every unscored vacancy; `integration.HybridJobScorer` sends the highest-ranked matches (up to `maxGeminiPerRun`) to `integration.gemini.GeminiScorer` for refinement and falls back to local scores if Gemini fails.
6. `integration.telegram.TelegramNotifier` formats and sends notifications above `minScore`; the repository stores each score and notification state.
7. `application.JobDigestApplication` coordinates the flow; `Main` only starts it and reports fatal failures.

## Main components

| Package/file | Responsibility |
| --- | --- |
| `application` | Digest orchestration and error handling. |
| `client.ApiClient` | Shared HTTP client, timeouts, response handling, and JSON parsing. |
| `config` | Typed runtime configuration, source definitions, environment-variable names, API endpoints, and defaults. |
| `domain` | Vacancy and scoring data records. |
| `source` | Provider-specific vacancy fetching, registry, and keyword filtering. |
| `integration` | Local/Gemini scoring, Supabase persistence, and Telegram messages. |
| `util` | Shared JSON and HTML-to-text helpers. |
| `sources.json` | Single list of categorized, enabled/disabled vacancy providers plus scoring settings. Categories are descriptive metadata. |
| `filters.properties` | Comma-separated include, title-exclusion, and local-scoring preferred terms. |

## Scoring components

- `integration.JobScorer` defines the batch scoring contract.
- `integration.LocalJobScorer` tokenizes CV and vacancy text and computes deterministic overlap scores.
- `integration.HybridJobScorer` selects positive local matches for Gemini and preserves local results on refinement failure.
- `integration.gemini.GeminiScorer` builds the Gemini request, handles quota retries, and delegates response validation.
- `integration.gemini.GeminiScoreResponseParser` validates response IDs, scores, verdicts, and summaries; `domain.JobScore` owns the shared score range and verdict mapping.

## Tests

Unit tests cover source configuration, vacancy identity, keyword filtering, HTML cleanup, local and hybrid scoring, Gemini result validation, and Telegram HTML escaping. They do not call live external APIs; add isolated HTTP integration tests if provider request/response behavior needs to be validated.
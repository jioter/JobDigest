# Feature map

JobDigest helps JobSeekers spend less time checking aggregators and more time evaluating relevant openings.
It gathers vacancies from the sources you configure, filters and scores them against your profile, and sends qualifying matches through Telegram.
The digest only covers configured sources and runs when the application is scheduled or started.

This file describes implemented behavior. See [`docs/flows.md`](docs/flows.md) for flow diagrams, [`docs/architecture.md`](docs/architecture.md) for package boundaries, and [`docs/contracts.md`](docs/contracts.md) for configuration and external-service contracts.

## What it does for job seekers

- **Consolidates job discovery:** checks configured RSS feeds and supported job boards instead of requiring repeated manual visits to each site.
- **Reduces noise:** configurable include keywords and title exclusions keep out roles that are unlikely to be relevant.
- **Makes a large list easier to prioritize:** scores vacancies for overlap with the candidate CV and can refine the strongest local matches with Gemini.
- **Turns checking into an alert:** sends Telegram notifications when the score meets the configured threshold.
- **Preserves progress across runs:** stores vacancies, scores, summaries, and notification state in Supabase; duplicate vacancy identities are ignored when saving.

## How a digest run works

1. `config.AppConfig` loads source definitions from `sources.json`, including declared locations, the selected locations and keyword filters from `filters.properties`, the candidate CV, and runtime settings.
2. `application.JobDigestApplication` selects sources whose declared locations match the configured selection, then `source.JobSourceRegistry` fetches enabled sources; this is source-level selection, not a check of each vacancy's location.
3. `source.JobFilters` applies include keywords and title exclusions before saving relevant vacancies.
4. `integration.supabase.SupabaseJobRepository` stores new vacancies and retrieves unscored ones for processing; existing vacancy identities are not inserted again.
5. `integration.LocalJobScorer` estimates CV/vacancy overlap. `integration.HybridJobScorer` may send the top positive local matches (up to `maxGeminiPerRun`) to Gemini for refinement; if Gemini refinement fails, local scores are retained.
6. `integration.telegram.TelegramNotifier` sends vacancies that meet `minScore`. Scores, summaries, verdicts, and notification state are then stored in Supabase.
7. `application.JobDigestApplication` coordinates the flow; `Main` starts it and reports fatal failures.

## Current limitations

- Telegram is the only implemented notification channel.
- The current workflow is single-user and configured through environment variables; Telegram self-registration, CV uploads, and per-user matches are planned, not implemented.
- Source locations are currently selected globally in `filters.properties`; making location or job-category preferences user-selectable is a possible later enhancement if needed.
- Coverage depends on the enabled sources, their availability, and how often the digest runs; it is not a real-time feed of every job on the market.
- Scores are prioritization aids, not a guarantee of role fit or a substitute for reviewing the full vacancy.
- Cover-letter preparation is a proposed backlog item, not a current feature.

## Planned product direction

The next product milestone is a private Telegram-first onboarding and personalized digest flow, including user-to-CV-to-vacancy data isolation. A web UI may be added later as another interface to the application workflows; it is not part of the initial milestone. See [`BACKLOG.md`](BACKLOG.md) for scope and acceptance outcomes.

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
| `sources.json` | Single list of vacancy providers, declared source locations, enabled/disabled state, and scoring settings. |
| `filters.properties` | Selected source locations (set to `Ukraine` in the checked-in file), plus comma-separated include, title-exclusion, and local-scoring preferred terms. |

## Scoring components

- `integration.JobScorer` defines the batch scoring contract.
- `integration.LocalJobScorer` tokenizes CV and vacancy text and computes deterministic overlap scores.
- `integration.HybridJobScorer` selects positive local matches for Gemini and preserves local results on refinement failure.
- `integration.gemini.GeminiScorer` builds the Gemini request, handles quota retries, and delegates response validation.
- `integration.gemini.GeminiScoreResponseParser` validates response IDs, scores, verdicts, and summaries; `domain.JobScore` owns the shared score range and verdict mapping.

## Tests

Unit tests cover source configuration, vacancy identity, keyword filtering, HTML cleanup, local and hybrid scoring, Gemini result validation, and Telegram HTML escaping. They do not call live external APIs; add isolated HTTP integration tests if provider request/response behavior needs to be validated.
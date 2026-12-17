# Configuration and integration contracts

This page records observed contracts in code and migrations. Provider API details can change independently; verify current upstream documentation before changing an adapter.

## Internal data and Java contracts

- `domain.Job` carries `source`, provider `id`, `title`, `company`, `url`, `location`, `description`, and `publishedAt`. Its `uid()` is `source + ":" + (id if nonblank, otherwise url)` and is the persistence deduplication key.
- `domain.JobScore` carries an integer score, verdict, and summary. Scores use the 0–100 range; verdict thresholds are `apply` at 70+, `maybe` at 40–69, otherwise `skip`. `minScore` separately controls Telegram notification eligibility.
- `source.JobSource` accepts a `SourceDefinition` and returns normalized `List<Job>` values. The registry currently supports `rss`, `greenhouse`, `lever`, and `remoteok`.
- `integration.JobScorer.scoreBatch(cv, jobs)` returns scores keyed by Supabase job ID. Gemini response parsing validates result identity and values before returning scores.
- `integration.supabase.JobRepository` inserts new jobs, reads unscored rows, and updates a row. Its current `JsonNode` row representation is adapter-facing and should not be treated as a public wire API.

## Configuration files and environment

`sources.json` contains exactly one `sources` array. Each entry has `type`, optional `name`, optional provider `url` (used by RSS), optional `enabled` (defaults true), and `locations`. Top-level scoring options include `minScore`, `maxScoredPerRun`, and `maxGeminiPerRun`. Greenhouse `name` is its board slug; Lever `name` is its account slug. RemoteOK uses the shared configured endpoint in `Constants`, not an entry URL.

`filters.properties` uses comma-separated `locations`, `include`, `excludeInTitle`, and `preferredTerms`. Selected locations are validated against locations declared in sources and select source coverage only. `SOURCES_CONFIG_PATH` and `FILTERS_CONFIG_PATH` can override file paths.

| Environment variable | Purpose | Data classification |
| --- | --- | --- |
| `CV_TEXT` | Candidate CV text used in scoring | Sensitive personal data; secret-store only |
| `SUPABASE_URL` | Supabase project endpoint | Deployment configuration |
| `SUPABASE_SERVICE_KEY` | Server-side Supabase REST credential | Secret; privileged access |
| `GEMINI_API_KEY` | Gemini API credential | Secret |
| `TELEGRAM_BOT_TOKEN` | Telegram bot credential | Secret |
| `TELEGRAM_CHAT_ID` | Notification destination | Private identifier/configuration |
| `GEMINI_MODEL`, `GEMINI_THINKING`, `GEMINI_API_BASE_URL` | Optional model request overrides | Non-secret deployment configuration |

Defaults and optional overrides are described in [`README.md`](../README.md) and `config.Constants`.

## Vacancy source adapters

All network calls reuse `client.ApiClient`; source feeds are normalized to `Job` before application-level filtering.

| Type | Observed request/input | Important mapping |
| --- | --- | --- |
| `rss` | HTTP GET to the configured entry `url`; XML `item` records | `guid`, `title`, `link`, `description`, `pubDate`; source becomes `rss-<name>` |
| `greenhouse` | HTTP GET `https://boards-api.greenhouse.io/v1/boards/{name}/jobs?content=true` | `id`, `title`, `absolute_url`, `location.name`, `content`, `updated_at` |
| `lever` | HTTP GET `https://api.lever.co/v0/postings/{name}?mode=json` | `id`, `text`, `hostedUrl`, `categories.location`, `descriptionPlain`, `createdAt` |
| `remoteok` | HTTP GET `https://remoteok.com/api` | Records with `position`; maps `id`, `position`, `company`, `url`, `location`, `description`, `date` |

RSS and board feeds are unauthenticated in the current implementation. Treat remote vacancy content as untrusted input; the Gemini prompt also labels CV and vacancy content as untrusted. Do not assume provider location metadata is a user-level eligibility check.

## Supabase persistence contract

The checked-in migration is `suprabase/migrations/001_init.sql` (directory spelling is part of the repository). It creates `public.jobs` with a generated `id`, unique non-null `uid`, source and vacancy fields, optional score/verdict/summary, `notified` default false, and `created_at`; indexes support unscored and score queries. RLS is enabled and access is revoked from `anon` and `authenticated` roles. The application uses `SUPABASE_SERVICE_KEY`, which is privileged and must remain server-side.

The adapter uses Supabase REST:

1. `POST /rest/v1/jobs?on_conflict=uid` with vacancy rows, `Prefer: resolution=ignore-duplicates,return=representation`; batches are limited by `Constants.JOBS_PER_DATABASE_BATCH`.
2. `GET /rest/v1/jobs?score=is.null&order=id.desc&limit={N}&select=id,title,company,url,location,description,source` to load jobs for scoring.
3. `PATCH /rest/v1/jobs?id=eq.{id}` with `score`, `verdict`, `summary`, and `notified` after each successfully processed score.

There is no user/account ownership column in the current schema. RLS restrictions on public roles do not constrain the server-side service key; future user-specific features must enforce tenant scoping in server-side queries and design/test policies before implementation.

## Gemini scoring contract

`GeminiScorer` calls `{GEMINI_API_BASE_URL}/{GEMINI_MODEL}:generateContent`, authenticates with `x-goog-api-key`, and sends `CV_TEXT` plus a batch of vacancy IDs, title, company, location, and description truncated to the configured constant. The request asks for JSON in `candidates[0].content.parts[0].text`, containing exactly one `{id, score, verdict, summary}` result per submitted job; parser validation is required before persistence. Output is capped at 768 tokens. The adapter can retry a transient 429 once when a usable retry delay is present; quota exhaustion fails refinement, and the hybrid scorer retains local results when Gemini refinement fails with a non-interruption exception. An interruption propagates to the application, which abandons scoring for that run.

The current implementation sends CV text to Gemini without a documented identifier-redaction step. Treat this as a material privacy boundary; see [`security-privacy.md`](security-privacy.md).

## Telegram notification contract

The notifier calls Telegram Bot API `sendMessage` using `chat_id`, `text`, `parse_mode=HTML`, and `disable_web_page_preview=true`. Vacancy/user-controlled text is HTML-escaped before formatting, and the message is truncated to the configured Telegram limit. The current destination is one configured `TELEGRAM_CHAT_ID`; there is no bot onboarding/update receiver in this repository.

## Test seams

Adapter tests use a local mock HTTP server and synthetic fixtures; CI does not call live vacancy providers, Supabase, Gemini, or Telegram. See [`testing.md`](testing.md) for evidence levels and missing E2E coverage.
# JobDigest

JobDigest collects vacancies from configured job boards and RSS feeds, filters them by keywords, scores all relevant jobs locally against a candidate CV, uses Gemini to refine the strongest matches, stores results in Supabase, and sends qualifying jobs to Telegram.

## Requirements

- Java 21
- Maven 3.9 or later
- A Supabase project with the `jobs` table expected by the application
- Gemini API access and a Telegram bot/chat

## Configuration

Configure vacancy providers and scoring limits in `sources.json`; keep all providers in its single `sources` array. Each source can have a `categories` list for organization, such as `Ukraine`, `Freelance`, `Global remote`, `Company career pages`, or `Specialist`; sources can belong to more than one category. Categories are descriptive only and do not affect fetching or scoring. Configure keyword filters in `filters.properties` using comma-separated values for `include`, `excludeInTitle`, and `preferredTerms`. For example, add role-specific terms to `preferredTerms` to adapt local scoring to another candidate profile; these receive the same strong weighting as technologies (designers might use `Figma`, `prototyping`, `accessibility`, and `design systems`). `include` and `excludeInTitle` filter vacancies before scoring, so use terms relevant to desired roles or those jobs will never reach the scorer. Empty or omitted filter values mean no terms for that filter. Local scoring emphasizes named technologies by default, while Gemini evaluates vacancies against the actual CV and does not assume a software-engineering target role. `maxScoredPerRun` limits the number of unscored vacancies processed per run, and `maxGeminiPerRun` limits how many locally ranked vacancies Gemini refines (default: 5; set to 0 to disable Gemini scoring). Every provider entry belongs to the `sources` list; supported `type` values are `rss`, `greenhouse`, `lever`, and `remoteok`. Set `enabled` to `false` to pause an entry without removing it.

Provide secrets and runtime overrides through environment variables:

| Variable | Required | Purpose |
| --- | --- | --- |
| `CV_TEXT` | Yes | Candidate CV text used for scoring; keep it in a secret store, not in the repository. |
| `SUPABASE_URL` | Yes | Supabase project URL. |
| `SUPABASE_SERVICE_KEY` | Yes | Supabase service key. |
| `GEMINI_API_KEY` | Yes | Gemini API key. |
| `TELEGRAM_BOT_TOKEN` | Yes | Telegram bot token. |
| `TELEGRAM_CHAT_ID` | Yes | Destination chat identifier. |
| `SOURCES_CONFIG_PATH` | No | Path to the source JSON file; defaults to `sources.json`. |
| `FILTERS_CONFIG_PATH` | No | Path to the filter properties file; defaults to `filters.properties`. |
| `GEMINI_MODEL` | No | Gemini model name; defaults to the value in `Constants`. |
| `GEMINI_THINKING` | No | Gemini thinking level; defaults to the value in `Constants`. |
| `GEMINI_API_BASE_URL` | No | Gemini API base URL override. |

For local execution, export the variables in your shell and run:

```bash
mvn test exec:java
```

The scheduled GitHub Actions workflow uses repository/environment secrets and runs unit tests before starting the digest. Making the repository public does not publish the stored secret values, but workflow logs are public and workflow code with access to secrets could expose them. Keep secrets in GitHub Actions secrets, never print them, and review workflow changes carefully.

## Project map

See [`FEATURE_MAP.md`](FEATURE_MAP.md) for the application flow and package responsibilities, [`BACKLOG.md`](BACKLOG.md) for planned improvements, and [`AGENTS.md`](AGENTS.md) for coding and refactoring conventions.
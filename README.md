# JobDigest

JobDigest collects vacancies from configured job boards and RSS feeds, filters them by keywords, scores all relevant jobs locally against a candidate CV, uses Gemini to refine the strongest matches, stores results in Supabase, and sends qualifying jobs to Telegram.

## Requirements

- Java 21
- Maven 3.9 or later
- A Supabase project with the `jobs` table expected by the application
- Gemini API access and a Telegram bot/chat

## Configuration

Configure the vacancy sources and scoring limits in `sources.json`. `maxScoredPerRun` limits the number of unscored vacancies processed per run, while `maxGeminiPerRun` limits how many locally ranked vacancies Gemini refines (default: 5; set to 0 to disable Gemini scoring). Local scoring emphasizes named technologies by default. To adapt it to another candidate profile, add role-specific terms to the top-level `preferredTerms` array; matching terms receive the same strong weighting as technologies (for example, designers might add `Figma`, `prototyping`, `accessibility`, and `design systems`). Also adjust `include` and `excludeInTitle`: they filter vacancies before scoring, so include terms relevant to the desired roles or those jobs will never reach the scorer. Gemini evaluates vacancies against the actual CV and does not assume a software-engineering target role. Every provider entry belongs to the `sources` list; supported `type` values are `rss`, `greenhouse`, `lever`, and `remoteok`. Set `enabled` to `false` to pause an entry without removing it.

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
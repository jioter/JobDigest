# JobDigest

** Tired of continuously searching Job aggregators for new offers? **

** Set up a Digest and get Notified when roles matching your interests appear.**

JobDigest checks the job boards and RSS feeds you choose, filters out roles that do not fit, compares relevant vacancies with your CV, and sends qualifying matches to Telegram. Spend less time refreshing sites and more time reviewing new opportunities across your configured sources.

## What it helps you do

- **Follow more of the market in one place:** collect vacancies from supported boards and RSS feeds on each digest run.
- **Cut down irrelevant results:** include roles by keyword and exclude unwanted terms from job titles.
- **Prioritize jobs that fit you:** compare vacancies with your CV, then optionally use Gemini to refine the strongest local matches.
- **Act on new matches sooner:** receive Telegram notifications for jobs that meet your score threshold.
- **Keep results between runs:** store vacancies and their scores, summaries, and notification state in Supabase.

See [`FEATURE_MAP.md`](FEATURE_MAP.md) for how a digest run works and what is currently supported. The project is licensed under the [MIT License](LICENSE).

For the architecture, external contracts, security/privacy baseline, testing strategy, and AI-assisted change workflow, see [`docs/README.md`](docs/README.md).

<details>
<summary>Setup and configuration (for people running JobDigest)</summary>

### Requirements

- Java 21
- Maven 3.9 or later
- A Supabase project with the `jobs` table expected by the application
- Gemini API access and a Telegram bot/chat

### Configure sources and filters

Configure vacancy providers and scoring limits in `sources.json`; keep all providers in its single `sources` array. Supported `type` values are `rss`, `greenhouse`, `lever`, and `remoteok`. Set `enabled` to `false` to pause a source without removing it, and declare its geographic coverage in `locations`. The comma-separated `locations` preference in `filters.properties` selects sources whose declared locations match; the checked-in file sets it to `Ukraine`. Its supported values are the union of the locations declared by the configured sources, and unknown values produce a configuration error. For example, set it to `Ukraine, Global remote` to include both. This is source-level selection, not per-vacancy location verification; sources without a matching `locations` value are not fetched.

Configure comma-separated `include`, `excludeInTitle`, and `preferredTerms` in `filters.properties`. Include terms match job titles or descriptions; excluded terms match titles. `preferredTerms` can adapt local scoring to a candidate profile (for example, designers might use `Figma`, `prototyping`, `accessibility`, and `design systems`). Empty or omitted keyword lists mean no terms. The checked-in `locations=Ukraine` setting selects Ukrainian sources; if using a separate filters file, set `locations` there to select sources. Local scoring emphasizes named technologies and preferred terms; Gemini can refine the strongest local matches against the CV. Each digest run batches the top five local matches into one Gemini scoring request, capped at 1024 generated tokens; only a rate-limit response can trigger one retry. Set `maxGeminiPerRun` to `0` to disable Gemini scoring or lower it to reduce usage further. `maxScoredPerRun` and `maxGeminiPerRun` control per-run limits.

### Environment variables

Provide secrets and runtime overrides through environment variables. Keep CV text and credentials in a secret store, never in the repository.

| Variable | Required | Purpose |
| --- | --- | --- |
| `CV_TEXT` | Yes | Candidate CV text used for scoring. |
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

The scheduled GitHub Actions workflow uses repository/environment secrets and runs unit tests before starting the digest. Making the repository public does not publish stored secret values: the public can view and fork the code, but only collaborators with write access can push branches to this repository. Workflow logs are public, and workflow code with access to secrets could expose them, so never print secrets and review workflow changes carefully.

Pull requests targeting `main` run the `test` job in `.github/workflows/pr-checks.yml`; that workflow has no secrets and only read access to repository contents. The secret-using digest workflow is restricted to `main`. These workflow checks do not prevent direct pushes on their own. To require pull requests, configure a repository ruleset in GitHub under **Settings → Rules → Rulesets**:

- Target the `main` branch and set the ruleset to **Active**.
- Require a pull request before merging and at least one approval.
- Require the `test` job from `.github/workflows/pr-checks.yml` to pass.
- Block force pushes and branch deletion; do not add bypass actors if administrators should also follow the rule.
- Under **Settings → Environments → prod**, restrict deployments to `main` so environment secrets are not available to runs on other branches.

Keep the `prod` environment unattended if scheduled digest runs should continue without manual approval. Repository administrators can change these settings, and no workflow can substitute for enforcing branch rules in GitHub settings.

</details>

## Project map

See [`FEATURE_MAP.md`](FEATURE_MAP.md) for the application flow and package responsibilities, [`BACKLOG.md`](BACKLOG.md) for planned improvements, and [`docs/README.md`](docs/README.md) for the engineering reference and change workflow.

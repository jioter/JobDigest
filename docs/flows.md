# Product and runtime flows

These diagrams represent implemented single-user behavior. Private onboarding, per-user profiles, CV uploads, and account deletion are backlog proposals, not current flows.

## Candidate-facing flow

```mermaid
flowchart TD
    Setup[Operator configures sources, filters, CV_TEXT, and credentials] --> Trigger[Scheduled run or manual run]
    Trigger --> Fetch[Fetch enabled sources matching selected source locations]
    Fetch --> Filter[Filter vacancy title/description by include and title-exclusion terms]
    Filter --> Save[Insert new vacancies by unique source identity]
    Save --> Pending[Load unscored vacancies up to configured limit]
    Pending --> Local[Calculate local CV/vacancy score]
    Local --> Refine{Positive local matches within Gemini limit?}
    Refine -- Yes --> Gemini[Ask Gemini to refine a batch]
    Refine -- No --> Threshold[Apply minimum notification score]
    Gemini -- Valid result --> Threshold
    Gemini -- Refinement failure --> Fallback[Retain local scores]
    Fallback --> Threshold
    Threshold -- Meets threshold --> Telegram[Send escaped Telegram HTML message]
    Threshold -- Below threshold --> Persist[Persist score, verdict, summary, and notified state]
    Telegram --> Persist
    Persist --> Done[Run completes]
```

The configured location list selects sources by their declared coverage; it does not verify each vacancy's actual location. Deduplication is by `Job.uid()` / the database's unique `uid` field. A score below the notification threshold is persisted without sending a message.

## Digest sequence

```mermaid
sequenceDiagram
    actor Operator
    participant Actions as GitHub Actions
    participant Main
    participant App as JobDigestApplication
    participant Source as JobSourceRegistry / providers
    participant DB as Supabase REST
    participant Model as Local scorer / Gemini
    participant Bot as Telegram Bot API

    Operator->>Actions: Manual run (or schedule triggers)
    Actions->>Actions: Check required secrets and files, then run tests
    Actions->>Main: mvn exec:java (main branch, prod environment)
    Main->>App: run()
    App->>App: Load AppConfig, select sources, and apply keyword filters
    App->>Source: Fetch enabled, location-matched source definitions
    Source-->>App: Normalized List<Job>
    App->>DB: POST new rows and ignore duplicate uid values
    App->>DB: GET score-is-null rows (bounded batch)
    DB-->>App: Pending vacancy rows
    App->>Model: Score batch using CV_TEXT
    opt Positive local candidates within Gemini limit
        Model->>Model: Gemini request and validate returned IDs and score data
    end
    Model-->>App: Map of database ID to JobScore
    loop Each returned score
        opt Score meets minScore
            App->>Bot: sendMessage(chat_id, escaped HTML text)
            Bot-->>App: HTTP response
        end
        App->>DB: PATCH score, verdict, summary, notified
    end
```

Source fetch failures are logged without payloads and do not stop other source attempts; interruption restores the interrupt flag and stops that source loop. A non-interruption Gemini refinement failure retains local scores; an interruption or local batch-scoring failure ends scoring for that run without marking rows scored. If a Telegram send fails, the row update is skipped for that vacancy; other per-job failures are logged and processing continues. Delivery and database update are separate calls, so exactly-once Telegram delivery is not guaranteed if sending succeeds but persistence fails; do not promise stronger semantics without a design and tests.

## Change-to-release flow

The implementation process is documented in [`workflow.md`](workflow.md). In brief: refine requirements and measurable acceptance criteria → write spec and verification mapping → record an ADR if a lasting decision is needed → implement and test → review/merge through PR CI → execute the main-branch digest workflow. The current workflow runs the application on a schedule or manually; it does not build/deploy a separate service artifact.
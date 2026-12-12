# Product improvement backlog

This document records planned improvements to make JobDigest easier to tailor and use. These are future work; the current behavior is described below so the plan does not imply that these capabilities already exist.

## Completed

Vacancy filters are configurable in `filters.properties`; `FILTERS_CONFIG_PATH` can point to an environment-specific file. The file supports comma-separated `include`, `excludeInTitle`, and `preferredTerms` values.

## 1. Provide a user-facing way to supply a CV

**Current behavior:** The application requires `CV_TEXT` as an environment variable. CV content is private candidate data and must not be committed to the repository or treated as an application credential.

**Goal:** Allow a user to provide or upload a CV without requiring them to put its contents in deployment-secret configuration.

**Design decisions to settle:**
- Where CV submission happens (for example, a private interface or a local file workflow).
- Whether and where CV text is stored, how long it is retained, and how a user can replace or delete it.
- Authentication, authorization, transport security, and protection against access by other users.
- Supported file types, size limits, text extraction, and handling of malformed or scanned documents.

**Acceptance outcomes:**
- CV content is private, access-controlled, and never written to logs or committed to the repository.
- The user can provide, update, and remove their CV, with retention behavior clearly documented.
- Scoring uses the user's current CV, and extraction or validation errors are reported without exposing the content.
- `CV_TEXT` remains a supported option or a migration path is documented.

## 2. Make vacancy source and company selection intentional

**Current behavior:** All provider entries are configured together in the `sources` array in `sources.json` and may have descriptive category tags such as Ukraine, freelance, global remote, or company career pages. Entries can be paused with `enabled: false`; the current examples select DOU, We Work Remotely, GitLab's Greenhouse board, Spotify's Lever board, and Remote OK. GitLab and Spotify are current configuration choices, not fixed company limitations in the provider adapters. Categories are organizational metadata and do not change fetching behavior.

**Goal:** Make it straightforward for users to select the vacancy sources and supported company boards they want, without editing application code for already-supported providers.

**Acceptance outcomes:**
- Users can enable, disable, add, or remove supported source entries through documented configuration.
- Company-board identifiers (such as Greenhouse board names and Lever account names) are clearly documented and validated where practical.
- The single `sources` array remains the source of truth; provider-specific top-level lists are not introduced.
- Default company/source choices are documented and can be changed without modifying Java code.

## 3. Support additional notification channels

**Current behavior:** Job notifications are delivered through Telegram.

**Goal:** Allow users to receive job notifications through Slack, Viber, or Discord as alternatives to Telegram.

**Design decisions to settle:**
- How users select and configure one or more notification channels.
- Which channel-specific credentials, destinations, and message-format limitations need configuration.
- Whether delivery failures in one channel should affect delivery through other configured channels.

**Acceptance outcomes:**
- Slack, Viber, and Discord can each be configured as notification destinations without requiring changes to the digest workflow.
- Credentials and deployment-specific destination values are supplied securely through environment variables and are never logged.
- Notifications communicate the same job information across supported channels, adapting formatting to each service as needed.
- Existing Telegram notification behavior remains supported.

## Suggested order

1. Clarify and improve source/company selection through the existing `sources` array.
2. Design CV submission only after privacy, storage, and access-control decisions are settled.
3. Add Slack, Viber, and Discord as configurable notification channels.
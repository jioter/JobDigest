# Product improvement backlog

This document records planned improvements to make JobDigest easier to tailor and use. These are future work; the current behavior is described below so the plan does not imply that these capabilities already exist.

## 1. Make vacancy filters easier to customize

**Current behavior:** `sources.json` already supports `include` and `excludeInTitle` arrays, and users can change them by editing that file. The committed defaults (`java`, `spring`, and `kotlin`, plus title exclusions) are oriented toward backend roles. `JobFilters` uses these terms before scoring.

**Goal:** Let users tailor included and excluded terms to their target roles, such as design, without changing application code or accidentally filtering out every vacancy.

**Acceptance outcomes:**
- Users can edit filter terms through a documented, user-friendly configuration path.
- Empty or omitted include/exclude lists have explicit, tested behavior.
- Invalid filter configuration is reported clearly, and matching remains case-insensitive and consistent with the documented rules.
- The existing `sources.json` workflow remains supported unless a replacement is deliberately designed.

## 2. Provide a user-facing way to supply a CV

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

## 3. Make vacancy source and company selection intentional

**Current behavior:** All provider entries are configured together in the `sources` array in `sources.json`. Entries can be paused with `enabled: false`; the current examples select DOU, We Work Remotely, GitLab's Greenhouse board, Spotify's Lever board, and Remote OK. GitLab and Spotify are current configuration choices, not fixed company limitations in the provider adapters.

**Goal:** Make it straightforward for users to select the vacancy sources and supported company boards they want, without editing application code for already-supported providers.

**Acceptance outcomes:**
- Users can enable, disable, add, or remove supported source entries through documented configuration.
- Company-board identifiers (such as Greenhouse board names and Lever account names) are clearly documented and validated where practical.
- The single `sources` array remains the source of truth; provider-specific top-level lists are not introduced.
- Default company/source choices are documented and can be changed without modifying Java code.

## Suggested order

1. Improve filter configuration and its documentation; this is already represented in `sources.json` and has the smallest scope.
2. Clarify and improve source/company selection through the existing `sources` array.
3. Design CV submission only after privacy, storage, and access-control decisions are settled.
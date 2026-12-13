# Product improvement backlog

This document records planned improvements to make JobDigest easier to tailor and use. These are future work; the current behavior is described below so the plan does not imply that these capabilities already exist.

## Completed

Vacancy filters are configurable in `filters.properties`; `FILTERS_CONFIG_PATH` can point to an environment-specific file. The file supports comma-separated `include`, `excludeInTitle`, and `preferredTerms` values.

## 1. Provide a user-facing way to supply and securely store a CV

**Current behavior:** The application requires `CV_TEXT` as an environment variable. CV content is private candidate data and must not be committed to the repository or treated as an application credential.

**Goal:** Allow a user to provide CV content as text or upload a file, without requiring them to put its contents in deployment-secret configuration, and store the CV securely in Supabase.

**Design decisions to settle:**
- Where CV submission happens (for example, a private interface or a local file workflow).
- Which file types are accepted and how their text is extracted before storage and scoring.
- How CV content is stored in Supabase, how long it is retained, and how a user can replace or delete it.
- Authentication, authorization, transport security, and protection against access by other users.
- Size limits and handling of malformed or scanned documents.
- How sensitive personal data (including name, surname, phone number, address, and other contact details) is identified and obfuscated before any CV content is sent to the LLM, while retaining enough context for useful scoring.

**Acceptance outcomes:**
- CV content is private, access-controlled, and never written to logs or committed to the repository.
- The user can provide CV text or upload a supported file, update or remove their CV, with retention behavior clearly documented.
- The CV is stored in Supabase with access restricted to its owner.
- Personal identifiers and contact details are obfuscated before CV content is sent to the LLM; the original CV is not sent to the LLM.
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

## 3. Support specialization-aware job targeting

**Current behavior:** Vacancy filtering uses general include and title-exclusion terms from `filters.properties`; it does not classify jobs by specialization or use specialization-specific skill vocabularies.

**Goal:** Let users target relevant job specializations and use a curated vocabulary of skills and tools for each specialization to improve vacancy matching.

**Design decisions to settle:**
- Which specializations to support initially, and whether non-technical roles share the same taxonomy as technical roles.
- How specialization-specific vocabularies are mined from active vacancies, reviewed, and regenerated reproducibly.
- How canonical skill names and aliases are maintained, including ambiguous abbreviations and terms that should only match in context.
- Whether specialization selection affects vacancy filtering, scoring, or both, and how it interacts with the existing configurable filters.

**Acceptance outcomes:**
- Users can select from documented, validated job specializations without changing application code.
- Each supported specialization has a maintainable skill/tool vocabulary with normalized aliases and a documented update process.
- Ambiguous short terms do not create noisy matches unless their surrounding context supports the intended skill.
- Existing filtering behavior remains available and works predictably alongside specialization-based targeting.

## 4. Provide a secure personal account and job cabinet

**Current behavior:** JobDigest is configured through environment variables and does not provide user accounts, a web interface, or user-specific vacancy and profile data.

**Goal:** Provide an authenticated personal area where each user can manage their profile, CV, notification preferences, and vacancies without exposing personal data or settings to other users.

**Design decisions to settle:**
- Which interface and authentication approach to use, including whether OAuth is needed for the MVP.
- How user identity, authorization, and data isolation are implemented for Supabase-backed records, including access policies and account deletion.
- Whether notification credentials are stored at all; if needed, how they are encrypted and managed in a vault rather than exposed in the UI or logs.
- Which personal data is necessary, how it is protected, and how long it is retained.
- Which cabinet capabilities belong in the MVP versus later iterations.

**Acceptance outcomes:**
- Users can securely sign in and access only their own profile, CV, application records, and notification settings.
- Personal data is protected in transit and at rest, and database access controls enforce per-user ownership.
- Secrets are not committed, displayed unnecessarily, or logged; any persisted integration credentials use an explicitly selected secure storage mechanism.
- Users can update their profile and remove their account and associated personal data according to documented retention behavior.

## 5. Track job applications

**Current behavior:** JobDigest presents scored vacancies but does not track which vacancies a user has applied to or the progress of those applications.

**Goal:** Let each user manage an application pipeline in their personal cabinet, linked to the relevant vacancy and company, with status and application materials in one place.

**Design decisions to settle:**
- Which statuses and transitions to support (for example, saved, planned, applied, interview, offer, rejected, or withdrawn), and whether users can customize them.
- How an application is mapped to a vacancy and company, including handling duplicate vacancies, missing company records, and vacancies that later disappear from a source.
- Which details to keep per application, such as applied date, feedback, cover-letter draft or final version, notes, and follow-up reminders.
- Whether application history is retained when a vacancy is removed and how users can edit or delete records.
- Whether export or synchronization with Notion is useful; treat it as a separate optional integration rather than a prerequisite for the tracker.

**Acceptance outcomes:**
- A user can add a vacancy to their application list and update its status over time.
- Each application is associated with its user and, where available, the corresponding vacancy and company; duplicate or unavailable vacancy cases remain manageable.
- The user can view and edit application dates, feedback, cover-letter content, and notes without those records being visible to other users.
- Users can search or filter their application list by company and status and can remove an application record.
- Notion export is not required for the initial tracker and, if pursued, has separate authorization, data-sharing, and export behavior requirements.

## 6. Configure notification preferences in the personal cabinet

**Current behavior:** Job notifications are delivered through Telegram.

**Goal:** Let users configure their notification destination through the personal cabinet, retaining Telegram as a viable MVP channel and allowing additional channels to be added later.

**Design decisions to settle:**
- Whether Telegram is sufficient for the MVP and which additional channels (such as Slack, Viber, or Discord) to prioritize.
- How users select and configure one or more notification channels in the interface.
- Which channel-specific credentials, destinations, and message-format limitations need configuration.
- Whether delivery failures in one channel should affect delivery through other configured channels.

**Acceptance outcomes:**
- Users can configure Telegram through the cabinet for the MVP, without requiring manual environment-variable setup for each user.
- Additional supported channels can be configured without requiring changes to the digest workflow.
- Credentials and deployment-specific destination values are handled securely and are never logged.
- Notifications communicate the same job information across supported channels, adapting formatting to each service as needed.
- Existing Telegram notification behavior remains supported.

## 7. Prepare a tailored cover-letter draft

**Current behavior:** JobDigest scores vacancies against a candidate CV and provides a match summary, but does not prepare application materials.

**Goal:** Help a candidate turn a job overview and their match with the role into a tailored cover-letter draft that they can review and edit before applying.

**Design decisions to settle:**
- Which job details and candidate-profile information are supplied to the drafting feature, and whether Gemini is used.
- How CV and job-description data are handled, retained, and protected when generating drafts.
- How the draft is presented, edited, and exported without submitting an application automatically.

**Acceptance outcomes:**
- A draft is relevant to the specific job overview and candidate match.
- Draft content is grounded in the supplied job and candidate information and does not invent experience or qualifications.
- The candidate can review and edit the draft before using it; generation never submits an application automatically.
- Sensitive CV and job data are handled securely and are not written to logs.

## Suggested order

1. Clarify and improve source/company selection through the existing `sources` array.
2. Define specialization-aware job targeting and maintain its vocabulary from active vacancy data.
3. Settle the secure account, authorization, and personal-data model that the cabinet, CV storage, and application tracker depend on.
4. Design CV submission only after privacy, storage, and access-control decisions are settled.
5. Deliver a focused cabinet MVP with Telegram preferences and application tracking; defer additional channels until prioritized.
6. Explore tailored cover-letter drafts after candidate-profile privacy and generation boundaries are defined; consider Notion export separately after the tracker is established.
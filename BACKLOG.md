# Product improvement backlog

This document records planned improvements to make JobDigest easier to tailor and use. These are future work; the current behavior is described below so the plan does not imply that these capabilities already exist.

## Completed

Vacancy filters are configurable in `filters.properties`; `FILTERS_CONFIG_PATH` can point to an environment-specific file. The checked-in file selects source locations with `locations=Ukraine` and supports comma-separated `include`, `excludeInTitle`, and `preferredTerms` values.

## 1. Build a Telegram-first personalized digest

**User problem:** Job seekers repeatedly check multiple sites and still worry they have missed relevant new roles; the current setup also asks each person to configure technical details before they can receive alerts.

**User story:** As a job seeker, I want to start a private chat with the bot, provide my CV and preferences, and receive alerts for relevant new vacancies, so I can spend less time searching and focus on deciding where to apply.

**Current behavior:** JobDigest is a scheduled, single-user workflow configured with `CV_TEXT` and one `TELEGRAM_CHAT_ID`. The global `locations` setting in `filters.properties` is set to `Ukraine` and selects sources by their declared `locations` in `sources.json`; it does not classify individual vacancy locations or filter by job category. Vacancy records and their score/notification state are shared rather than associated with individual candidates. There is no bot registration or CV upload flow.

**Goal:** Let a job seeker start a private conversation with the Telegram bot, provide a CV and basic job preferences, and receive personalized digests of new matching vacancies. Telegram is the first user-facing experience; a web UI is not required for this milestone. Keep the application workflows and data model independent of Telegram-specific update handling where practical, so a future UI can reuse them.

**Design decisions to settle:**
- Bind an account to the Telegram user and private-chat identifiers supplied when the user starts the bot. Do not require users to find or type their chat ID; request a phone number only if a later, explicit feature needs it and the user opts in.
- Define private-chat onboarding, consent and data-use messaging, account stop/deletion behavior, and whether bot updates are handled through polling or a webhook. Keep the always-available bot update handler separate from the scheduled digest runner.
- Redesign persistence around shared vacancy records and user-owned profiles, preferences, CVs, and user-vacancy matches. A match should have its own score, summary/verdict, and notification/delivery state for each user, so one user's result cannot suppress another user's alert.
- Plan a safe migration from global job score/notification state, including treatment of existing data and duplicate vacancy identities.
- Define location preferences separately from job-category/specialization preferences, including the supported choices (such as `Ukraine` and `Global remote`), how users discover/configure those choices, and how missing or ambiguous vacancy metadata is handled. The current source-level location selection is only a global configuration approximation; decide whether per-user selection should use provider coverage, vacancy location, or both.
- Decide initial per-user preferences (such as role keywords, exclusions, and minimum score), source-selection boundaries, and safeguards for per-run scoring cost and volume.
- Choose supported CV formats, upload-size limits, text extraction behavior, and handling for malformed or scanned files.
- Store the original upload as a private Supabase Storage object and extracted text separately; define retention, replacement, and deletion behavior for both, plus handling of the redacted LLM input.
- Design authorization and database policies for every user-owned record. Server-side service credentials bypass Supabase row-level security, so application queries must still scope every operation to the intended account.
- Decide how direct identifiers (such as names, contact details, addresses, and social-profile URLs) are detected and obfuscated before Gemini requests; explain that obfuscation reduces exposure but cannot guarantee removal of all identifying information.

**Acceptance criteria:**
- Starting the bot in a private chat creates or resumes an account bound to Telegram's supplied user and chat identifiers; onboarding never asks the user to enter a chat ID or phone number.
- Before collecting a CV, onboarding states what data is collected, where it is used, and the applicable retention policy, and records the user's consent. A user can stop notifications; account deletion removes the user's profile, CV objects and text, preferences, matches, and other associated personal data according to the documented deletion policy.
- A user can upload, replace, and delete a CV in the documented supported formats and size limits. The original is stored in a private Supabase Storage object and extracted text separately; unsupported, oversized, malformed, or unextractable files are rejected with a content-free explanation. Replacement and deletion remove the prior stored file and extracted text.
- The Gemini request contains extracted CV text after the documented identifier-obfuscation step and never contains the original uploaded file. CV files, extracted text, identifiers, and credentials do not appear in application logs; retention periods and deletion behavior are documented.
- Each CV and preference set belongs to one user, and the persistence model stores score, summary/verdict, and delivery state per unique user-vacancy match, not as shared vacancy state.
- A user can select one or more supported locations and job categories; unsupported choices are rejected clearly, and digest eligibility excludes vacancies outside those choices according to the documented missing-metadata policy.
- Given the same fetched vacancy and two users with different CVs or preferences, scoring and eligibility are evaluated independently and each notification contains only its recipient's qualifying matches. Re-running a digest does not resend a confirmed delivery; retry behavior for ambiguous Telegram API outcomes is documented and tested.
- Database-policy tests with user-scoped access and repository/application tests using server-side service credentials demonstrate that one user cannot read or modify another user's profile, CV metadata/text, preferences, or matches.
- A migration test or documented migration check demonstrates that existing single-user data is handled according to the approved migration plan. `CV_TEXT` and `TELEGRAM_CHAT_ID` either continue to work during the transition or have a documented and verified single-user migration path.
- A user can complete onboarding, CV management, preference setup, and digest receipt through Telegram without a web UI; a web interface is not required for this milestone.

## 2. Make vacancy source and company selection intentional

**User problem:** Users may only want vacancies from particular job boards or companies, but unclear source configuration can make it difficult to control which opportunities appear in their digest.

**User story:** As a job seeker, I want to choose supported job sources and company boards, so my digest reflects the places where I want to look for work.

**Current behavior:** All provider entries are configured together in the `sources` array in `sources.json`. Each entry declares its geographic/source coverage in `locations`; the checked-in `filters.properties` selects `Ukraine`. Entries can also be paused with `enabled: false`; the current examples select DOU, Djinni, and freelance.ua for Ukraine. Location matching is source-level, not a check of each vacancy's actual location. GitLab and Spotify are current configuration choices, not fixed company limitations in the provider adapters.

**Goal:** Make it straightforward for users to select the vacancy sources and supported company boards they want, without editing application code for already-supported providers.

**Acceptance criteria:**
- A user can enable, disable, add, or remove supported source entries by editing the documented `sources` array; configuration examples show each supported source type.
- Required company-board identifiers (such as Greenhouse board names and Lever account names) are documented, and invalid or missing identifiers produce a clear configuration error rather than silently selecting the wrong board.
- Source loading reads the single `sources` array; no provider-specific top-level source lists are introduced.
- Default source choices are documented, and changing a source choice requires no Java code change.

## 3. Support specialization-aware job targeting

**User problem:** Broad keyword filters can miss relevant roles or surface noisy matches when the same skill terms mean different things across job specializations.

**User story:** As a job seeker, I want to select my job specialization and have matching consider its relevant skills and tools, so I can more easily spot suitable vacancies without sorting through as many irrelevant listings.

**Current behavior:** Vacancy filtering uses general include and title-exclusion terms from `filters.properties`; it does not classify jobs by specialization or use specialization-specific skill vocabularies.

**Goal:** Let users target relevant job specializations and use a curated vocabulary of skills and tools for each specialization to improve vacancy matching.

**Design decisions to settle:**
- Which specializations to support initially, and whether non-technical roles share the same taxonomy as technical roles.
- How specialization-specific vocabularies are mined from active vacancies, reviewed, and regenerated reproducibly.
- How canonical skill names and aliases are maintained, including ambiguous abbreviations and terms that should only match in context.
- Whether specialization selection affects vacancy filtering, scoring, or both, and how it interacts with the existing configurable filters.

**Acceptance criteria:**
- A user can select any specialization in the documented supported list; unknown specialization values are rejected with a clear validation result, without requiring application-code changes to select a supported value.
- Every supported specialization has a version-controlled skill/tool vocabulary, normalized aliases, and a documented update process.
- Tests using representative vacancy examples show that ambiguous short terms match only when the configured contextual evidence for the intended skill is present.
- Tests confirm existing include and title-exclusion filters retain their behavior when specialization targeting is enabled, and that specialization targeting does not bypass those filters.

## 4. Track job applications

**User problem:** Once a user finds a promising vacancy, it is easy to lose track of whether they saved it, applied, or need to follow up.

**User story:** As a job seeker, I want to record each application and its progress alongside the vacancy, so I can keep my job search organized and know what needs attention.

**Current behavior:** JobDigest presents scored vacancies but does not track which vacancies a user has applied to or the progress of those applications.

**Goal:** After personalized accounts and matches exist, let each user track application progress against the relevant vacancy. This is a later capability and should work through the Telegram-first experience initially; a future UI may provide another view of the same records.

**Design decisions to settle:**
- Which statuses and transitions to support (for example, saved, planned, applied, interview, offer, rejected, or withdrawn), and whether users can customize them.
- How an application is mapped to a vacancy and company, including handling duplicate vacancies, missing company records, and vacancies that later disappear from a source.
- Which details to keep per application, such as applied date, feedback, cover-letter draft or final version, notes, and follow-up reminders.
- Whether application history is retained when a vacancy is removed and how users can edit or delete records.
- Whether export or synchronization with Notion is useful; treat it as a separate optional integration rather than a prerequisite for the tracker.

**Acceptance criteria:**
- A user can create an application record for a vacancy and update it through each status in the documented status model; invalid transitions or statuses are rejected according to the documented rules.
- Each application is owned by exactly one user and links to the corresponding vacancy/company when available; duplicate or unavailable vacancies can still be identified and managed without losing the application record.
- A user can view and edit the supported application details (including dates, feedback, cover-letter content, and notes); authorization tests confirm another user cannot read or modify those details.
- Search and status/company filters return only the user's matching application records, and deleting a record removes it from subsequent queries.
- Notion export is outside the initial tracker acceptance scope; if implemented later, it has separate authorization, data-sharing, and export criteria.

## 5. Prepare a tailored cover-letter draft

**User problem:** Turning a vacancy and a candidate's relevant experience into a focused cover letter takes time, and generic drafts may not reflect the actual role or candidate.

**User story:** As a job seeker, I want a draft based on the job overview and my match to the role, so I can prepare a relevant letter faster while reviewing and editing it myself.

**Current behavior:** JobDigest scores vacancies against a candidate CV and provides a match summary, but does not prepare application materials.

**Goal:** Help a candidate turn a job overview and their match with the role into a tailored cover-letter draft that they can review and edit before applying.

**Design decisions to settle:**
- Which job details and candidate-profile information are supplied to the drafting feature, and whether Gemini is used.
- How CV and job-description data are handled, retained, and protected when generating drafts.
- How the draft is presented, edited, and exported without submitting an application automatically.

**Acceptance criteria:**
- For a representative set of job/CV fixtures, a reviewer can trace each draft's role-specific claims to the supplied job overview or candidate information; the review procedure and fixtures are documented.
- The same review confirms drafts do not claim skills, experience, or qualifications absent from the supplied candidate information, and unsupported or missing information is not filled in as fact.
- A candidate can review and edit a draft before use; generating a draft does not submit an application or contact an employer.
- Sensitive CV and job data are excluded from application logs, and tests or review checks verify that logging and error paths do not include their contents.

## Suggested order

1. Design the user-to-CV-to-vacancy data model, privacy boundaries, and migration from the current single-user schema before changing persistence.
2. Implement private Telegram onboarding, consent, account binding, stop/deletion controls, and the bot update handler.
3. Add secure CV upload, extraction, private storage, replacement/deletion, and identifier obfuscation for Gemini.
4. Deliver per-user preferences, scoring, match records, and idempotent personalized Telegram digests while reusing shared vacancy fetching.
5. Improve source/company selection and specialization-aware targeting through the existing source configuration and validated user preferences.
6. Add application tracking and tailored cover-letter drafts only after user-scoped matches and CV privacy are established; treat additional notification channels and a web UI as later extensions.
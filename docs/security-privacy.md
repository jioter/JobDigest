# Security and privacy baseline

This is an engineering baseline, not a legal opinion, certification, or claim of GDPR compliance. The product handles CV data and sends it to external processors, so privacy review is a release requirement for user-facing expansion and any material change in data use.

## Current data flow and posture

| Data | Current handling | Boundary / concern |
| --- | --- | --- |
| CV text | Loaded from `CV_TEXT`; included in Gemini scoring requests | Personal data leaves the runtime for Gemini; no identifier redaction or user consent flow is implemented |
| Vacancy descriptions and scoring outputs | Persisted in Supabase `public.jobs` | One shared, single-user dataset; retention/deletion is not automated by the application |
| Notifications | Qualifying vacancy title, company, location, URL, score, summary, and verdict sent to one Telegram chat | Telegram is an external recipient; current flow is not per-user isolated |
| Credentials | Supplied as environment variables / GitHub environment secrets | Never commit, print, or include in request/error logs |
| Runtime logs | Operational counts, source names, vacancy database IDs, HTTP status/error class | Keep free of CV text, provider response/request bodies, tokens, and unnecessary personal data |

Supabase migration enables RLS and revokes `anon`/`authenticated` access, but the application uses the service key, which bypasses those end-user policies. The service credential therefore remains a high-impact secret, and the current single-user application must not be presented as a tenant-isolated service.

## Required controls for changes

- Keep credentials in an approved secret store/environment; request only the GitHub Actions permissions needed. Review any workflow/action change that can access production secrets. Keep secret-using digest execution restricted to the protected `main`/`prod` path as documented in `README.md`.
- Never log CVs, identifiers, full prompts, job descriptions, API request/response bodies, authorization headers, bot-token URLs, or secrets. Use parameterized operational logs and sanitized error messages.
- Treat source feeds, job descriptions, and CV text as untrusted content. Do not execute embedded instructions; preserve prompt-injection defenses and validate model output before persistence or notification.
- Use HTTPS for external service calls; avoid new data recipients or fields without a documented purpose, minimization decision, and contract update.
- For any multi-user persistence, make ownership explicit in the schema and every repository operation. Test both database policy behavior and application scoping, including service-role paths; RLS alone is insufficient when using the service key.
- Preserve a deletion/retention path for new personal data. Do not add CV upload/storage or extra identifiers until access control, size/type limits, retention, replacement/deletion, and logging behavior are specified and tested.

## GDPR and privacy review gates

CV text can contain directly identifying and other sensitive personal information; GDPR applicability depends on the controller, users, processing purpose, and deployment context. Before onboarding real users or expanding personal-data processing, the responsible controller/privacy adviser should document at least:

1. Controller/processor roles, purpose, lawful basis, transparency/privacy notice, and consent where consent is the chosen basis (including how consent is recorded/withdrawn).
2. Data categories, minimization, retention periods, deletion behavior, and handling of access/rectification/erasure requests.
3. Supabase, Gemini, and Telegram processing terms, data locations, international transfers, subprocessors, and any required agreements or transfer safeguards.
4. Whether a DPIA or other formal risk assessment is required, especially before systematic processing or sensitive/high-risk use.
5. Authentication, authorization, tenant isolation, incident response, and verification evidence for the actual deployment.

The current scheduled single-user tool does not implement onboarding consent, user account deletion, CV retention controls, or a GDPR request workflow. Document these as unmet requirements—not as delivered features. For the planned personalized digest, acceptance criteria in `BACKLOG.md` already include consent, user-scoped data, deletion, and data-handling constraints; add verification for every criterion before implementation.

## Security verification for changes

Map relevant acceptance criteria to at least one automated test, isolated integration/security check, or explicit manual review. For changes touching secrets, persistence, authorization, prompts, or personal data, include negative cases and verify logs/error paths do not reveal sensitive values. Use synthetic data in automated tests; never commit real CV content or production credentials.
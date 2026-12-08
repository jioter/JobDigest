---
sessionId: session-261207-001137-1v1n
---

# Requirements

### Goal
Add a root-level `BACKLOG.md` recording the requested product improvements and making their current state and intended outcomes clear.

### Backlog items
1. **User-configurable filters:** The current `sources.json` has `include` and `excludeInTitle` arrays, but the committed terms are Java-oriented. Record the goal of letting users tailor those filters without changing application code, including clear behavior for empty or invalid settings.
2. **CV upload:** The current application requires `CV_TEXT` from the environment. Record a user-facing way to provide/upload a CV without treating CV content as an application secret, with privacy, storage, and access-control decisions called out for later design.
3. **Selectable vacancy companies/sources:** The existing `sources` array already configures providers and `enabled` flags, but currently selects GitLab and Spotify by default. Record the goal of letting users choose desired companies or manage supported company entries through configuration instead of relying on those fixed defaults.

### Scope
- In scope: document these improvements as actionable backlog entries, with priority/order, current behavior, desired outcome, and acceptance criteria or decisions still to settle.
- Out of scope: implement filtering UX, CV upload/storage, or new provider/company adapters.

# Technical Design

### Documentation changes
- Add `BACKLOG.md` at the repository root, alongside `README.md` and `FEATURE_MAP.md`.
- Ground the entries in the existing configuration and flow: `sources.json`, `config.AppConfig`, `source.JobFilters`, `config.SourceDefinition`, `source.JobSourceRegistry`, and `application.JobDigestApplication`.
- Explicitly state that filters and enabled source entries are currently configurable by editing `sources.json`; the improvement is user-friendliness and choice, not introducing configuration where none exists. Note that CV text is currently supplied through `CV_TEXT` and must not be committed.
- Add a short link to `BACKLOG.md` in the `README.md` project/documentation section so users can find the list.

# Validation

### Documentation checks
- Confirm `BACKLOG.md` covers all three requested improvements and distinguishes existing behavior from future work.
- Confirm references to `sources.json`, `CV_TEXT`, and source selection match the current implementation and `README.md`.
- Check Markdown structure and links; no application behavior or tests change in this documentation-only task.

# Delivery Steps

###   Step 1: Write the improvement backlog
A root `BACKLOG.md` records all three requested improvements as actionable, prioritized follow-up items.
- Describe current filter configuration and the desired way for users to tailor include/exclude terms without code edits.
- Document CV upload as a separate user-facing capability from credential configuration, and flag privacy/storage/access decisions for its future design.
- Capture company/source selection, accurately noting the existing `sources` array and `enabled` setting while identifying GitLab and Spotify as current defaults rather than fixed provider limitations.
- Give each entry a goal and acceptance outcomes or explicitly unresolved design decisions.

###   Step 2: Link and validate the backlog
The README provides a discoverable link to the new backlog, and its statements match current project behavior.
- Add a `BACKLOG.md` link in the `README.md` project documentation section.
- Cross-check backlog descriptions against `sources.json`, `config.AppConfig`, `source.JobFilters`, `config.SourceDefinition`, `source.JobSourceRegistry`, and `application.JobDigestApplication`.
- Check Markdown headings and links; no code or runtime behavior is changed.
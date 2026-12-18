import ael
import ael.impl
import ael.ref

ael.Requirement("relevant_job_digest") {
    title = "Relevant job digest"
    statement = "The operator receives configured vacancies prioritized against the candidate profile through Telegram."
    description = "Only enabled sources matching configured source coverage participate in each scheduled or manual run."
}

ael.Component("entrypoint") {
    title = "Process entry point"
    statement = "The process entry point starts one application run and reports fatal failures."
    uses = [ref.component("application")]
}

ael.Component("application") {
    title = "Digest application"
    statement = "The application coordinates configuration, vacancy collection, persistence, scoring, and notification for each digest run."
    uses = [
        ref.component("client"),
        ref.component("config"),
        ref.component("domain"),
        ref.component("integration"),
        ref.component("source"),
    ]
    satisfies = [ref.requirement("relevant_job_digest")]
}

ael.Component("client") {
    title = "HTTP client"
    statement = "The shared client centralizes outbound HTTP requests and JSON response handling."
    forbids = [ael.Forbid(ref.component("application")) {per = [ref.decision("package_boundaries")]}]
}

ael.Component("config") {
    title = "Runtime configuration"
    statement = "Typed configuration loads sources, filters, environment values, endpoints, and runtime limits."
    uses = [ref.component("util")]
    forbids = [ael.Forbid(ref.component("application")) {per = [ref.decision("package_boundaries")]}]
}

ael.Component("domain") {
    title = "Business domain"
    statement = "Domain records represent normalized vacancies and scores independently of I/O adapters."
    forbids = [
        ael.Forbid(ref.component("application")) {per = [ref.decision("package_boundaries")]},
        ael.Forbid(ref.component("client")) {per = [ref.decision("package_boundaries")]},
        ael.Forbid(ref.component("config")) {per = [ref.decision("package_boundaries")]},
        ael.Forbid(ref.component("integration")) {per = [ref.decision("package_boundaries")]},
        ael.Forbid(ref.component("source")) {per = [ref.decision("package_boundaries")]},
    ]
}

ael.Component("source") {
    title = "Vacancy sources"
    statement = "Source adapters normalize provider records and apply configured vacancy keyword filters."
    uses = [ref.component("client"), ref.component("config"), ref.component("domain")]
    forbids = [ael.Forbid(ref.component("application")) {per = [ref.decision("package_boundaries")]}]
}

ael.Component("integration") {
    title = "Service integrations"
    statement = "Integration adapters score vacancies, persist results, and send Telegram notifications."
    uses = [ref.component("client"), ref.component("config"), ref.component("domain"), ref.component("util")]
    forbids = [ael.Forbid(ref.component("application")) {per = [ref.decision("package_boundaries")]}]
}

ael.Component("util") {
    title = "Shared utilities"
    statement = "Small reusable helpers provide JSON, HTML cleanup, and URL encoding operations."
    forbids = [ael.Forbid(ref.component("application")) {per = [ref.decision("package_boundaries")]}]
}

ael.Operation(ref.component("application"), "run_digest") {
    title = "Run a digest"
    statement = "The application processes configured vacancies and notifies the operator about qualifying matches."
    pre = ["CV_TEXT and required service credentials are present in the environment."]
    errors = {
        configuration = "Invalid or missing configuration prevents the run from starting.",
        scoring = "A scoring failure leaves the remaining vacancies unscored for a later run.",
    }
    satisfies = [ref.requirement("relevant_job_digest")]
}

ael.Flow("scheduled_digest") {
    title = "Scheduled digest"
    statement = "A digest run collects, filters, scores, persists, and reports configured vacancy matches."
    mode = "pipeline"
    trigger = ref.component("application").operation("run_digest")
    steps = [
        ref.component("config"),
        ref.component("source"),
        "Insert new vacancies by unique source identity and load a bounded set of unscored rows from Supabase.",
        "Calculate local scores and optionally refine a bounded positive shortlist with Gemini.",
        "Send Telegram messages for scores meeting the configured threshold, then persist score and notification state.",
    ]
    satisfies = [ref.requirement("relevant_job_digest")]
}

ael.Decision("package_boundaries") {
    title = "Preserve package boundaries"
    statement = "Main stays thin, application coordinates the workflow, and lower-level packages remain independent of orchestration."
    rationale = "The modular monolith keeps provider parsing and external I/O behind focused packages while making the workflow testable."
    governs = [
        ref.component("entrypoint"),
        ref.component("application"),
        ref.component("client"),
        ref.component("config"),
        ref.component("domain"),
        ref.component("integration"),
        ref.component("source"),
        ref.component("util"),
    ]
    rejected_alternatives = {
        "provider_logic_in_application": "It couples workflow orchestration to provider-specific parsing and makes adapters harder to replace.",
        "domain_depends_on_adapters": "It would make business records depend on I/O and external-system details.",
    }
}

impl.Bind(ref.component("entrypoint")) {
    owns = [impl.glob("src/main/java/dev/jobdigest/Main.java")]
}

impl.Bind(ref.component("application")) {
    owns = [impl.glob("src/main/java/dev/jobdigest/application/**")]
}

impl.Bind(ref.component("client")) {
    owns = [impl.glob("src/main/java/dev/jobdigest/client/**")]
}

impl.Bind(ref.component("config")) {
    owns = [impl.glob("src/main/java/dev/jobdigest/config/**")]
}

impl.Bind(ref.component("domain")) {
    owns = [impl.glob("src/main/java/dev/jobdigest/domain/**")]
}

impl.Bind(ref.component("source")) {
    owns = [impl.glob("src/main/java/dev/jobdigest/source/**")]
}

impl.Bind(ref.component("integration")) {
    owns = [impl.glob("src/main/java/dev/jobdigest/integration/**")]
}

impl.Bind(ref.component("util")) {
    owns = [impl.glob("src/main/java/dev/jobdigest/util/**")]
}

impl.Bind(ref.requirement("relevant_job_digest")) {
    unverified = [impl.Gap {reason = "AEL v0.3.0 does not index Java; Maven tests and repository documentation remain the verification evidence."}]
}

impl.Bind(ref.component("application").operation("run_digest")) {
    unverified = [impl.Gap {reason = "Java operation and test symbols are not indexed by AEL v0.3.0; run the Maven test suite separately."}]
}
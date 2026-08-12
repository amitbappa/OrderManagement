# Continuous integration and release candidates

GitHub Actions is used because both repositories are hosted on GitHub. Normal
jobs have `contents: read` only and never deploy. Superseded branch and pull
request validation runs are cancelled; manually started candidate runs are not.

## Triggers and gates

Pull requests to `master` run `backend-verify` in the backend repository and
the Android `android-fast` gate. Pushes to `master` and manual Android validation
runs also execute `android-full`. The separately dispatched `release-candidate`
workflow validates selected backend and Android refs in parallel, then creates
combined staging-candidate evidence. It does not deploy staging or production.

Backend validation uses Java 21, Docker-backed PostgreSQL Testcontainers, and
`./mvnw clean verify`. Android validation uses Java 21, the repository Gradle
wrapper, Android SDK platform 37.1, and the unchanged fast/full QA scripts.

## Artifacts

Successful backend validation stores the executable Spring Boot JAR and a
manifest with its SHA-256, source commit, Java/project version, build time, and
highest repository Flyway migration. A `SNAPSHOT` JAR is validation/staging-only;
a public production release must use an immutable non-SNAPSHOT version.

Android full validation stores Food and Market release APKs, the FoodNest release
APK and Play-format AAB, three distinct R8 mappings, SHA-256 values, sizes, and a
provenance manifest. With no `dev-signing.properties` in a clean checkout,
these are **CI VALIDATION ARTIFACTS — NOT FOR DISTRIBUTION**. They are unsigned;
the debug keystore is never used for release. Local development signing remains
local QA only, and future Google Play upload signing is separate Phase 6F work.
FoodNest (`com.creativemind.woodenapple`) is the intended future public customer
target with selectable FOOD/MARKET commerce. Food and Market remain fixed-channel
internal QA/regression targets. The FoodNest AAB is a Play-format validation
artifact, not authorization to upload or publish. Mappings reduce obfuscation and
should remain in authenticated artifact storage.
Validation artifacts and reports are retained for 14 days; manual candidate
evidence is retained for 30 days. These are operational defaults, not compliance
retention commitments.

Backend, FoodNest, Food, and Market remain independently releasable. The combined
manual candidate is compatibility evidence only; it does not couple their version
numbers or deploy any component.

## Configuration and secrets

Normal CI requires no production database, JWT, Android signing, Firebase Admin,
cloud, or deployment secrets. Tracked module-local `google-services.json` files
are Firebase client configuration. Crashlytics mapping upload is explicitly OFF
in normal CI; builds generate and verify mappings locally without Firebase
network access. No intentional crash is generated.

When no API URL is supplied, Android release validation uses
`https://release-api-not-configured.invalid/`. A protected manual candidate may
receive an HTTPS staging URL ending in `/` through workflow input or, later, a
protected CI environment. Temporary tunnel URLs must not be committed.

Pull requests, including forks, use no privileged secrets. Future staging and
production credentials belong in protected CI environments or platform secret
injection and must never be placed in workflow YAML.

## Operational and database scope

Normal backend CI runs all Flyway/PostgreSQL Testcontainers tests. It syntax-
checks production helper scripts and exercises safe negative preflight cases,
but it never touches production or runs a real production backup. Backup/restore
drills remain protected operator actions; a disposable drill may later be added
to a manual staging environment if its runtime is reliable.

The manual candidate can accept an explicit staging API URL but does not contact
or deploy a staging system. After a real staging platform exists, the existing
`prod-smoke.sh` should run only as a protected post-deploy gate.

## Repository controls and future publication

Protect `master` with pull requests and the stable per-repository checks
`backend-verify` and `android-fast`. Require `android-full` on default-branch
release evidence, restrict force pushes, and require a protected manual approval
for staging candidates.
Before deployment, bind the exact commit to manifests, SHA-256 values, Flyway
version, and application version; this is release evidence, not a claim of
bit-for-bit reproducibility.

Future publication should follow validation → protected staging deployment →
smoke → human approval → platform-specific production deployment. Production
backend automation and Google Play signing/publication are not implemented here.
Real customer payment-provider integration remains a separate production blocker.

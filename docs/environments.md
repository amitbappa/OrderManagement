# Application environments

No value packaged in an Android application is secret. Backend credentials and
signing material must never be placed in Android `BuildConfig`.

## Android local debug

Food and Market debug builds default to the current development backend:

```text
http://192.168.1.186:8080/
```

Override it without editing tracked files:

```bash
ORDER_DEBUG_API_BASE_URL=http://10.0.2.2:8080/ ./gradlew :app-food:assembleDebug :app-market:assembleDebug
```

Debug builds allow cleartext traffic for local development. Food remains FOOD and
Market remains MARKET; the URL does not control channel identity.

## Android release and staging

Release builds use an externally supplied HTTPS URL:

```bash
ORDER_API_BASE_URL=https://api.your-domain.example/ \
  ./gradlew :app-food:assembleRelease :app-market:assembleRelease
```

The equivalent untracked Gradle property is `ORDER_API_BASE_URL`. The URL must use
HTTPS and end with `/`. When it is absent, release builds use the intentionally
non-routable `https://release-api-not-configured.invalid/` marker. Such an APK is
build-verifiable but is not ready for network/device QA.

CI follows the same fallback rule. See [ci.md](ci.md) for validation artifacts
and the manual staging-candidate workflow; CI never commits a temporary tunnel URL.

Release builds disallow cleartext traffic and keep `BuildConfig.DEBUG == false`, so
development Payment sandbox UI remains disabled.

## Backend development

Run with the `dev` Spring profile. That profile owns localhost database defaults,
development JWT material, seed data, verbose SQL, and dev-only payment controls.
Values may be overridden with environment variables.

## Backend production

Production deployment must supply at least:

```text
DB_URL
DB_USERNAME
DB_PASSWORD
JWT_SECRET
```

`JWT_SECRET` must contain at least 32 UTF-8 bytes. Future payment-provider and
webhook secrets must also be supplied through the deployment secret manager or
environment, never Android or tracked properties.

The current bespoke compatibility migrations and `ddl-auto=update` require a
separate deployment review before production. CORS, logging, datasource-pool
tuning, TLS termination, and client error exposure also remain deployment/security
hardening work.

# Application environments

No value packaged in an Android application is secret. Backend credentials and
signing material must never be placed in Android `BuildConfig`.

## Standard Customer development

Follow **Git pull → Open project → Build → Run → Test**. [Shared development standard](https://github.com/amitbappa/Order-Backend/blob/master/docs/project/DEVELOPMENT_WORKFLOW.md)

1. Update the normal OrderManagement checkout from the canonical remote. Use a fast-forward-only pull on a clean baseline branch.
2. Open the project root in Android Studio, sync Gradle, and select **debug** for **app-customer**. The combined FOOD/MARKET package is `com.creativemind.woodenapple`.
3. In **Run > Edit Configurations**, create a **Gradle** configuration for the project root. Set the task to `:app-customer:assembleDebug` and add `ORDER_DEBUG_API_BASE_URL` with the approved DEV origin and its trailing slash. For a shared DEV endpoint, use its approved HTTPS origin. Save the configuration locally and run it to build the APK with that environment.
4. Run the resulting `app-customer/build/outputs/apk/debug/app-customer-debug.apk` on an approved device with synthetic data. Verify the expected signing identity before an in-place update.
5. Test the affected flows and run the [app test gates](testing.md). Record the target, origin, revision and verification scope.

Use the environment override for the build invocation. It takes precedence over
the same-named Gradle property. Keep temporary endpoints out of tracked source,
shared run configurations and global Gradle settings. Keep the ordinary
Customer package and its existing payment controls. Use the approved isolated
procedures for supply-tax or billing QA and the existing release procedures
for signed artifacts.

For a local emulator Backend, the equivalent one-invocation override is:

```bash
ORDER_DEBUG_API_BASE_URL=http://10.0.2.2:8080/ ./gradlew :app-customer:assembleDebug
```

The fixed `app-food` and `app-market` targets remain available for their existing
regression scope. They accept the same Debug URL override, and their channel
identity is fixed independently of the selected origin.

### Moto G45 isolated desktop HTTPS

Use the owner-local `.gradle/moto-local-https/trust.gradle` init script when
assembling the standard Customer Debug package for the desktop HTTPS origin
`https://127.0.0.1:18449/`. This configuration packages the existing public
desktop CA for the exact loopback IP, uses system trust for other domains,
and disables cleartext. Keep the init script and public certificate in the
approved local configuration. The ordinary combined Debug assembly uses a
different network-security configuration.

```bash
ORDER_DEBUG_API_BASE_URL=https://127.0.0.1:18449/ \
  ./gradlew --init-script .gradle/moto-local-https/trust.gradle :app-customer:assembleDebug
```

Before an in-place Moto installation, run the preflight against the exact
approved APK digest, previous approved signing certificate digest and current
public desktop CA and leaf certificate:

```bash
python3 scripts/verify-moto-https-apk.py \
  app-customer/build/outputs/apk/debug/app-customer-debug.apk \
  --sha256 "$APPROVED_APK_SHA256" --signer-sha256 "$APPROVED_SIGNER_SHA256" \
  --build-tools "$ANDROID_BUILD_TOOLS" \
  --ca .gradle/moto-local-https/res/raw/bazaarilla_desktop_ca.pem \
  --leaf-cert "$DESKTOP_PUBLIC_LEAF_CERT"
```

The preflight verifies compiled manifest and network-security resources,
public CA equality, leaf certificate/IP validation, package and signer,
exact digest, DEV origin and disabled payment/QA flags. A failed preflight
blocks installation. It requires only public certificates and does not
install an APK or alter device trust.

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

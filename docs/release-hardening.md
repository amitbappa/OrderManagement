# Release hardening

## Logging

Android production source has no HTTP or application logger. Release code must not
log Authorization headers, tokens, passwords, request/response bodies containing
credentials, profile/address data, or complete payment/order objects. Any future
debug logger must be explicitly disabled or sanitized in release.

Backend default logging is INFO with Spring Security and Hibernate SQL constrained
to WARN and Hibernate bind-value logging disabled. Development seed/reset logs may
report aggregate operational counts, but must not include credentials or PII.

## Error exposure

Expected domain 4xx responses retain their intentional client messages. Unexpected
exceptions are logged server-side with their stack trace and return only:

```text
An unexpected error occurred
```

Existing access-denied domain messages remain client-visible because tested Review
and Profile flows rely on them. Framework-vs-domain 403 exception separation remains
a targeted follow-up; server error responses must never include exception class
names, stack traces, SQL details, or filesystem paths.

## R8

Food and Market release builds use R8 with Android's optimized default rules and
the shared root `proguard-rules.pro`. Gson reflectively constructs the network DTO
package, whose unannotated fields currently use Kotlin/source names as JSON names.
The project rules therefore keep DTO classes alive and unoptimized while allowing
their class names to be obfuscated, and separately retain DTO fields and field
names. Retrofit annotation/signature metadata is retained; Hilt and Retrofit
dependency consumer rules remain authoritative.

After both release builds, run the artifact guard:

```text
./scripts/verify-release-r8.sh
```

It checks representative response DTOs across Auth, Catalog, Product, Cart,
Address, Checkout, Orders, Wishlist, Review, Profile, and Payment in each mapping
file, and fails if DTO field mappings indicate JSON-name obfuscation. The full
pre-manual QA gate runs this check automatically.

Resource shrinking remains disabled until minified applications have completed
device QA; launcher, theme, Compose, and dynamically referenced resource behavior
must be proven before enabling it.

Release mappings are generated at:

```text
app-food/build/outputs/mapping/release/mapping.txt
app-market/build/outputs/mapping/release/mapping.txt
```

Mapping files are build artifacts and must not be committed. Retain the mapping for
every distributed production build in secure release storage so future stack traces
can be deobfuscated.

## Manual verification

Automated builds cannot prove every reflection and serialization path. Minified Food
and Market releases still require device/emulator smoke testing of authentication,
catalog/Product variants, Wishlist, Cart, Checkout, Orders, and Payment screens.
Release Payment sandbox controls must remain absent.

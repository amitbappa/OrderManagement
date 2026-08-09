# Firebase Crashlytics

## Firebase applications

- Food: `com.thinking.foodorder`
- Market: `com.thinking.marketorder`

Each application owns its Firebase plugins, SDK dependency, and module-local
`google-services.json`. Core, feature, and navigation modules do not depend on
Firebase.

## Collection policy

Crashlytics automatic collection is disabled for debug builds and enabled for
release builds through application build-type manifest configuration. Analytics
is not installed. The integration does not set Crashlytics user IDs or custom
keys.

Never send credentials, tokens, Authorization headers, passwords, email, phone,
addresses, request/response bodies, cart/order/Wishlist contents, or payment data
to Crashlytics logs, keys, identifiers, or exception metadata.

## R8 and mappings

Release builds retain `SourceFile` and `LineNumberTable` alongside the existing
Retrofit and Gson DTO rules. Local mappings remain at:

- `app-food/build/outputs/mapping/release/mapping.txt`
- `app-market/build/outputs/mapping/release/mapping.txt`

Retain the exact mapping for every distributed release. Normal QA defaults
`CRASHLYTICS_MAPPING_UPLOAD_ENABLED` to false so builds remain offline-safe.
Mapping upload is an explicit publication/validation action:

```bash
CRASHLYTICS_MAPPING_UPLOAD_ENABLED=true ./scripts/verify-crashlytics-release.sh
```

## Delivery validation

For initial validation only, add a temporary target-application bootstrap crash
that cannot appear in normal UI, build and install the exact release, trigger it,
then relaunch so Crashlytics can upload the report. Verify each report in its
matching Firebase application and confirm source file/line deobfuscation against
that build's mapping. Remove the trigger, search the repository for test-crash
markers, and rebuild both final releases before distribution.

Never retain a public or hidden permanent crash trigger in production source.

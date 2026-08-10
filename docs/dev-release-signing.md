# Development release signing

> **Development release keystore only. Do not use this key for Google Play production signing.**

## First-time setup

```bash
./scripts/setup-dev-release-signing.sh
```

The script creates one local development keystore at
`$HOME/.android/thinking-order-dev-release.jks` and an ignored, permission-restricted
`dev-signing.properties` file. It never overwrites an existing signing setup.

## Build signed releases

```bash
./gradlew :app-food:assembleRelease :app-market:assembleRelease
```

Without `dev-signing.properties`, Gradle preserves the existing unsigned release
build behavior for CI and other developers.

## Verify signatures

Use the newest Android SDK `apksigner` available locally:

```bash
apksigner verify --verbose app-food/build/outputs/apk/release/app-food-release.apk
apksigner verify --verbose app-market/build/outputs/apk/release/app-market-release.apk
```

Certificate metadata and its SHA-256 fingerprint can be inspected without printing
passwords using `apksigner verify --print-certs <apk>`.

## Install

```bash
adb install -r app-food/build/outputs/apk/release/app-food-release.apk
adb install -r app-market/build/outputs/apk/release/app-market-release.apk
```

If a build signed by another key is installed with the same application ID, Android
may require uninstalling it before installing this release APK.

For Google Play, configure separate Food and Market upload keys. Do not promote this
shared local development key to a production or Play upload key.

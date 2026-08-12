#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd -- "$SCRIPT_DIR/.." && pwd)"
cd "$REPO_ROOT"

if [[ "${CRASHLYTICS_MAPPING_UPLOAD_ENABLED:-}" != "true" ]]; then
    printf 'FAIL: set CRASHLYTICS_MAPPING_UPLOAD_ENABLED=true for explicit Firebase mapping upload.\n' >&2
    exit 1
fi

for config in app-food/google-services.json app-market/google-services.json app-customer/google-services.json; do
    [[ -f "$config" ]] || { printf 'FAIL: missing %s\n' "$config" >&2; exit 1; }
done

printf '==== Build minified Crashlytics releases and upload mappings ====\n'
./gradlew \
    :app-food:assembleRelease \
    :app-market:assembleRelease \
    :app-customer:assembleRelease \
    :app-food:uploadCrashlyticsMappingFileRelease \
    :app-market:uploadCrashlyticsMappingFileRelease \
    :app-customer:uploadCrashlyticsMappingFileRelease

"$SCRIPT_DIR/verify-release-r8.sh"

for mapping in \
    app-food/build/outputs/mapping/release/mapping.txt \
    app-market/build/outputs/mapping/release/mapping.txt \
    app-customer/build/outputs/mapping/release/mapping.txt; do
    [[ -s "$mapping" ]] || { printf 'FAIL: missing mapping: %s\n' "$mapping" >&2; exit 1; }
    printf 'PASS: %s\n' "$mapping"
done

printf 'CRASHLYTICS RELEASE VALIDATION: PASS\n'

#!/usr/bin/env bash
set -euo pipefail

repo_root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
output="${1:-$repo_root/build/ci-artifacts/android-manifest.txt}"

find_release_apk() {
    local module="$1"
    local -a matches=()
    mapfile -t matches < <(find "$repo_root/$module/build/outputs/apk/release" -maxdepth 1 -type f -name '*.apk' -print | sort)
    if [[ "${#matches[@]}" -ne 1 ]]; then
        printf 'Expected exactly one %s release APK, found %s\n' "$module" "${#matches[@]}" >&2
        return 1
    fi
    printf '%s\n' "${matches[0]}"
}

command -v sha256sum >/dev/null
food_apk="$(find_release_apk app-food)"
market_apk="$(find_release_apk app-market)"
food_mapping="$repo_root/app-food/build/outputs/mapping/release/mapping.txt"
market_mapping="$repo_root/app-market/build/outputs/mapping/release/mapping.txt"
[[ -s "$food_mapping" ]] || { echo 'Food R8 mapping is missing' >&2; exit 1; }
[[ -s "$market_mapping" ]] || { echo 'Market R8 mapping is missing' >&2; exit 1; }

if [[ -f "$repo_root/dev-signing.properties" ]]; then
    signing_classification='local-development-signed-validation'
else
    signing_classification='unsigned-ci-validation-not-for-distribution'
fi

mkdir -p "$(dirname "$output")"
{
    printf 'artifact_type=android-release-validation\n'
    printf 'git_commit=%s\n' "${GITHUB_SHA:-$(git -C "$repo_root" rev-parse HEAD)}"
    printf 'build_time_utc=%s\n' "$(date -u +'%Y-%m-%dT%H:%M:%SZ')"
    printf 'build_type=release\n'
    printf 'signing_classification=%s\n' "$signing_classification"
    printf 'food_application_id=com.thinking.foodorder\n'
    printf 'food_filename=%s\n' "$(basename "$food_apk")"
    printf 'food_sha256=%s\n' "$(sha256sum "$food_apk" | awk '{print $1}')"
    printf 'food_mapping_present=true\n'
    printf 'market_application_id=com.thinking.marketorder\n'
    printf 'market_filename=%s\n' "$(basename "$market_apk")"
    printf 'market_sha256=%s\n' "$(sha256sum "$market_apk" | awk '{print $1}')"
    printf 'market_mapping_present=true\n'
    printf 'release_api_configuration=%s\n' "$([[ -n "${ORDER_API_BASE_URL:-}" ]] && echo externally-supplied-https || echo non-routable-ci-fallback)"
} > "$output"

printf 'ANDROID CI ARTIFACT MANIFEST: PASS\n%s\n' "$output"

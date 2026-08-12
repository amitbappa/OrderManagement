#!/usr/bin/env bash
set -euo pipefail

repo_root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
evidence_dir="$repo_root/build/ci-artifacts"
output="${1:-$evidence_dir/android-manifest.txt}"

find_release_apk() {
    local module="$1"
    local -a matches=()
    mapfile -t matches < <(find "$repo_root/$module/build/outputs/apk/release" -maxdepth 1 -type f -name '*.apk' -print | sort)
    [[ "${#matches[@]}" -eq 1 ]] || { printf 'Expected exactly one %s release APK, found %s\n' "$module" "${#matches[@]}" >&2; return 1; }
    printf '%s\n' "${matches[0]}"
}

command -v sha256sum >/dev/null
command -v jarsigner >/dev/null
build_tools_dir="$(find "${ANDROID_HOME:?ANDROID_HOME is required}/build-tools" -mindepth 1 -maxdepth 1 -type d | sort -V | tail -1)"
aapt_bin="$build_tools_dir/aapt"
apksigner_bin="$build_tools_dir/apksigner"
[[ -x "$aapt_bin" && -x "$apksigner_bin" ]] || { echo 'Android aapt/apksigner build tools are required' >&2; exit 1; }
if [[ "${CI:-false}" == true && -e "$repo_root/dev-signing.properties" ]]; then
    echo 'CI evidence refuses local signing configuration' >&2
    exit 1
fi
[[ "${CRASHLYTICS_MAPPING_UPLOAD_ENABLED:-false}" == false ]] || { echo 'CI evidence requires Crashlytics mapping upload disabled' >&2; exit 1; }

food_apk="$(find_release_apk app-food)"
market_apk="$(find_release_apk app-market)"
foodnest_apk="$(find_release_apk app-customer)"
foodnest_aab="$repo_root/app-customer/build/outputs/bundle/release/app-customer-release.aab"
food_mapping="$repo_root/app-food/build/outputs/mapping/release/mapping.txt"
market_mapping="$repo_root/app-market/build/outputs/mapping/release/mapping.txt"
foodnest_mapping="$repo_root/app-customer/build/outputs/mapping/release/mapping.txt"
jvm_test_count_file="$repo_root/build/qa/jvm-test-count.txt"
for file in "$foodnest_aab" "$food_mapping" "$market_mapping" "$foodnest_mapping" "$jvm_test_count_file"; do
    [[ -s "$file" ]] || { printf 'Required artifact missing: %s\n' "$file" >&2; exit 1; }
done

verify_apk() {
    local apk="$1" expected_id="$2"
    local actual_id
    actual_id="$($aapt_bin dump badging "$apk" | sed -n "s/^package: name='\([^']*\)'.*/\1/p")"
    [[ "$actual_id" == "$expected_id" ]] || { printf 'APK identity mismatch: expected %s, got %s\n' "$expected_id" "$actual_id" >&2; return 1; }
    if [[ "${CI:-false}" == true ]] && "$apksigner_bin" verify "$apk" >/dev/null 2>&1; then
        printf 'APK unexpectedly signed: %s\n' "$apk" >&2
        return 1
    fi
}
verify_apk "$food_apk" com.thinking.foodorder
verify_apk "$market_apk" com.thinking.marketorder
verify_apk "$foodnest_apk" com.creativemind.woodenapple
if jarsigner -verify "$foodnest_aab" 2>&1 | grep -Fq 'jar verified.'; then
    echo 'FoodNest AAB unexpectedly signed' >&2
    exit 1
fi
aab_manifest_strings="$(unzip -p "$foodnest_aab" base/manifest/AndroidManifest.xml | strings)"
grep -Fq 'com.creativemind.woodenapple' <<< "$aab_manifest_strings" || {
    echo 'FoodNest AAB identity evidence is missing' >&2; exit 1;
}

mkdir -p "$evidence_dir"
cp "$food_apk" "$evidence_dir/food-release-unsigned.apk"
cp "$market_apk" "$evidence_dir/market-release-unsigned.apk"
cp "$foodnest_apk" "$evidence_dir/foodnest-release-unsigned.apk"
cp "$foodnest_aab" "$evidence_dir/foodnest-release-unsigned.aab"
cp "$food_mapping" "$evidence_dir/food-r8-mapping.txt"
cp "$market_mapping" "$evidence_dir/market-r8-mapping.txt"
cp "$foodnest_mapping" "$evidence_dir/foodnest-r8-mapping.txt"

foodnest_badging="$($aapt_bin dump badging "$evidence_dir/foodnest-release-unsigned.apk" | head -1)"
foodnest_version_code="$(sed -n "s/.*versionCode='\([^']*\)'.*/\1/p" <<< "$foodnest_badging")"
foodnest_version_name="$(sed -n "s/.*versionName='\([^']*\)'.*/\1/p" <<< "$foodnest_badging")"
android_commit="${GITHUB_SHA:-$(git -C "$repo_root" rev-parse HEAD)}"

mkdir -p "$(dirname "$output")"
{
    printf 'artifact_type=android-release-validation\n'
    printf 'classification=staging-candidate-no-production-deployment\n'
    printf 'android_git_commit=%s\n' "$android_commit"
    printf 'build_time_utc=%s\n' "$(date -u +'%Y-%m-%dT%H:%M:%SZ')"
    printf 'java_version=%s\n' "$(java -version 2>&1 | head -1)"
    printf 'gradle_version=%s\n' "$(sed -n 's#.*gradle-\([0-9.]*\)-bin.*#\1#p' "$repo_root/gradle/wrapper/gradle-wrapper.properties")"
    printf 'agp_version=%s\n' "$(sed -n 's/^agp = "\([^"]*\)"/\1/p' "$repo_root/gradle/libs.versions.toml")"
    printf 'kotlin_version=%s\n' "$(sed -n 's/^kotlin = "\([^"]*\)"/\1/p' "$repo_root/gradle/libs.versions.toml")"
    printf 'signing_classification=%s\n' "$([[ "${CI:-false}" == true ]] && echo unsigned-ci-validation-not-for-distribution || echo local-validation-signing-may-apply-to-fixed-targets)"
    printf 'release_api_configuration=%s\n' "$([[ -n "${ORDER_API_BASE_URL:-}" ]] && echo externally-supplied-https || echo validation-only-non-production-api-configuration)"
    printf 'crashlytics_mapping_upload=false\n'
    printf 'android_validation_gate=PASS\nandroid_jvm_test_count=%s\n' "$(<"$jvm_test_count_file")"
    printf 'food_validation=PASS\nmarket_validation=PASS\nfoodnest_validation=PASS\n'
    printf 'food_application_id=com.thinking.foodorder\nfood_channel_model=fixed-FOOD-QA-regression\n'
    printf 'food_apk_filename=food-release-unsigned.apk\nfood_apk_sha256=%s\n' "$(sha256sum "$evidence_dir/food-release-unsigned.apk" | awk '{print $1}')"
    printf 'food_mapping_filename=food-r8-mapping.txt\nfood_mapping_sha256=%s\n' "$(sha256sum "$evidence_dir/food-r8-mapping.txt" | awk '{print $1}')"
    printf 'market_application_id=com.thinking.marketorder\nmarket_channel_model=fixed-MARKET-QA-regression\n'
    printf 'market_apk_filename=market-release-unsigned.apk\nmarket_apk_sha256=%s\n' "$(sha256sum "$evidence_dir/market-release-unsigned.apk" | awk '{print $1}')"
    printf 'market_mapping_filename=market-r8-mapping.txt\nmarket_mapping_sha256=%s\n' "$(sha256sum "$evidence_dir/market-r8-mapping.txt" | awk '{print $1}')"
    printf 'foodnest_application_id=com.creativemind.woodenapple\nfoodnest_display_name=FoodNest\nfoodnest_channel_model=selectable-FOOD-MARKET-future-public-target\n'
    printf 'foodnest_version_code=%s\nfoodnest_version_name=%s\n' "$foodnest_version_code" "$foodnest_version_name"
    printf 'foodnest_apk_filename=foodnest-release-unsigned.apk\nfoodnest_apk_size_bytes=%s\nfoodnest_apk_sha256=%s\n' "$(stat -c %s "$evidence_dir/foodnest-release-unsigned.apk")" "$(sha256sum "$evidence_dir/foodnest-release-unsigned.apk" | awk '{print $1}')"
    printf 'foodnest_aab_filename=foodnest-release-unsigned.aab\nfoodnest_aab_size_bytes=%s\nfoodnest_aab_sha256=%s\n' "$(stat -c %s "$evidence_dir/foodnest-release-unsigned.aab")" "$(sha256sum "$evidence_dir/foodnest-release-unsigned.aab" | awk '{print $1}')"
    printf 'foodnest_mapping_filename=foodnest-r8-mapping.txt\nfoodnest_mapping_sha256=%s\n' "$(sha256sum "$evidence_dir/foodnest-r8-mapping.txt" | awk '{print $1}')"
    printf 'foodnest_firebase_project=order-7b33b\nfoodnest_firebase_android_package=com.creativemind.woodenapple\n'
    printf 'foodnest_crashlytics_collection=debug-off-release-on\nfoodnest_analytics=absent\n'
} > "$output"

(cd "$evidence_dir" && sha256sum \
    food-release-unsigned.apk food-r8-mapping.txt \
    market-release-unsigned.apk market-r8-mapping.txt \
    foodnest-release-unsigned.apk foodnest-release-unsigned.aab foodnest-r8-mapping.txt \
    > android-artifacts.sha256)

printf 'ANDROID CI ARTIFACT MANIFEST: PASS\n%s\n' "$output"

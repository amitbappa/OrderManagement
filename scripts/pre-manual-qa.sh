#!/usr/bin/env bash
set -Eeuo pipefail

SCRIPT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd -- "$SCRIPT_DIR/.." && pwd)"
cd "$REPO_ROOT"

MODE="full"
case "${1:-}" in
    "") ;;
    --fast) MODE="fast" ;;
    --release) MODE="full" ;;
    *) printf 'Usage: %s [--fast|--release]\n' "$0" >&2; exit 2 ;;
esac

CURRENT_PHASE="startup"
CURRENT_COMMAND=""
TOTAL_START=$SECONDS
ARCH_TIME=0
FOCUSED_TIME=0
JVM_TIME=0
LINT_TIME=0
BUILD_TIME=0

section() { printf '\n==== %s ====\n' "$1"; }
run() {
    CURRENT_COMMAND="$(printf '%q ' "$@")"
    printf '+ %s\n' "$CURRENT_COMMAND"
    "$@"
}
on_error() {
    local status=$?
    printf '\nPRE-MANUAL QA GATE: FAILED\n' >&2
    printf 'Phase: %s\nCommand: %s\nExit status: %s\n' \
        "$CURRENT_PHASE" "$CURRENT_COMMAND" "$status" >&2
    exit "$status"
}
trap on_error ERR

if [[ "$MODE" == "fast" ]]; then
    printf 'FAST MODE IS NOT A RELEASE/PRE-MANUAL FULL GATE\n'
fi

CURRENT_PHASE="Architecture guards"
section "$CURRENT_PHASE"
phase_start=$SECONDS
run "$SCRIPT_DIR/architecture-guards.sh"
ARCH_TIME=$((SECONDS - phase_start))

CURRENT_PHASE="Authentication tests"
section "$CURRENT_PHASE"
phase_start=$SECONDS
run ./gradlew :core-auth:testDebugUnitTest :feature-auth:testDebugUnitTest

CURRENT_PHASE="Network and navigation tests"
section "$CURRENT_PHASE"
run ./gradlew :core-network:testDebugUnitTest :app-navigation:testDebugUnitTest

CURRENT_PHASE="Feature and target tests"
section "$CURRENT_PHASE"
run ./gradlew \
    :feature-catalog:testDebugUnitTest \
    :feature-product:testDebugUnitTest \
    :feature-cart:testDebugUnitTest \
    :feature-address:testDebugUnitTest \
    :feature-orders:testDebugUnitTest \
    :feature-profile:testDebugUnitTest \
    :feature-wishlist:testDebugUnitTest \
    :feature-review:testDebugUnitTest \
    :feature-checkout:testDebugUnitTest \
    :feature-payment:testDebugUnitTest \
    :feature-notifications:testDebugUnitTest \
    :app-food:testDebugUnitTest \
    :app-market:testDebugUnitTest \
    :app-customer:testDebugUnitTest
FOCUSED_TIME=$((SECONDS - phase_start))

CURRENT_PHASE="Full JVM suite"
section "$CURRENT_PHASE"
phase_start=$SECONDS
run ./gradlew test
JVM_TIME=$((SECONDS - phase_start))
test_count="$({
    find . -path '*/build/test-results/testDebugUnitTest/TEST-*.xml' -type f -print0 |
        xargs -0 -r grep -h -o '<testcase '
} 2>/dev/null | wc -l)"
printf 'Discovered JVM tests: %s\n' "$test_count"
[[ "$test_count" -gt 0 ]] || { printf 'No JVM test results discovered\n' >&2; exit 1; }

if [[ "$MODE" == "full" ]]; then
    CURRENT_PHASE="Lint"
    section "$CURRENT_PHASE"
    phase_start=$SECONDS
    run ./gradlew lint
    LINT_TIME=$((SECONDS - phase_start))

    CURRENT_PHASE="Clean target builds"
    section "$CURRENT_PHASE"
    phase_start=$SECONDS
    run ./gradlew clean

    section "Food Build"
    run ./gradlew :app-food:assembleDebug
    run ./gradlew :app-food:assembleRelease

    section "Market Build"
    run ./gradlew :app-market:assembleDebug
    run ./gradlew :app-market:assembleRelease

    section "Customer Build"
    run ./gradlew :app-customer:assembleDebug
    run ./gradlew :app-customer:assembleRelease

    section "Release R8 DTO Verification"
    run "$SCRIPT_DIR/verify-release-r8.sh"

    section "Target Tests and Lint After Clean"
    run ./gradlew :app-food:testDebugUnitTest :app-food:lintDebug
    run ./gradlew :app-market:testDebugUnitTest :app-market:lintDebug
    run ./gradlew :app-customer:testDebugUnitTest :app-customer:lintDebug
    BUILD_TIME=$((SECONDS - phase_start))
else
    CURRENT_PHASE="Fast debug builds"
    section "$CURRENT_PHASE"
    phase_start=$SECONDS
    run ./gradlew :app-food:assembleDebug
    run ./gradlew :app-market:assembleDebug
    run ./gradlew :app-customer:assembleDebug
    BUILD_TIME=$((SECONDS - phase_start))
fi

CURRENT_PHASE="Git structural sanity"
section "$CURRENT_PHASE"
run git diff --check
printf 'Git status (informational; a dirty worktree is allowed):\n'
git status --short

if [[ "$MODE" == "full" ]]; then
    CURRENT_PHASE="APK verification"
    section "$CURRENT_PHASE"
    find_release_apk() {
        local module="$1"
        local matches=()
        mapfile -t matches < <(find "$module/build/outputs/apk/release" -maxdepth 1 -type f -name '*.apk' -print | sort)
        [[ ${#matches[@]} -eq 1 ]] || {
            printf 'Expected exactly one %s release APK, found %s\n' "$module" "${#matches[@]}" >&2
            return 1
        }
        printf '%s' "${matches[0]}"
    }
    apks=(
        app-food/build/outputs/apk/debug/app-food-debug.apk
        "$(find_release_apk app-food)"
        app-market/build/outputs/apk/debug/app-market-debug.apk
        "$(find_release_apk app-market)"
        app-customer/build/outputs/apk/debug/app-customer-debug.apk
        "$(find_release_apk app-customer)"
    )
    for apk in "${apks[@]}"; do
        [[ -f "$apk" ]] || { printf 'Missing APK: %s\n' "$apk" >&2; exit 1; }
        printf 'APK: %s\n' "$REPO_ROOT/$apk"
    done
fi

mkdir -p build/qa
printf '%s\n' "$test_count" > build/qa/jvm-test-count.txt

total_time=$((SECONDS - TOTAL_START))
section "Timing Summary"
printf 'Architecture checks: %ss\n' "$ARCH_TIME"
printf 'Focused tests:      %ss\n' "$FOCUSED_TIME"
printf 'Complete JVM suite: %ss\n' "$JVM_TIME"
if [[ "$MODE" == "full" ]]; then
    printf 'Lint:               %ss\n' "$LINT_TIME"
else
    printf 'Lint:               SKIPPED (fast mode)\n'
fi
printf 'Builds/target gate: %ss\n' "$BUILD_TIME"
printf 'Total:              %ss\n' "$total_time"

printf '\n========================================\n'
printf 'PRE-MANUAL QA GATE: PASS\n'
printf 'Automated checks are green. Manual device QA may begin.\n'
printf '========================================\n'

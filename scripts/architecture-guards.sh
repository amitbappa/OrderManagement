#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd -- "$SCRIPT_DIR/.." && pwd)"
cd "$REPO_ROOT"

pass() { printf 'PASS: %s\n' "$1"; }
fail() { printf 'FAIL: %s\n' "$1" >&2; exit 1; }

printf '==== Architecture Guards ====\n'

# Guard A: application targets must consume shared code through Gradle modules.
if rg -n 'srcDir[s]?\s*\(\s*"\.\./app|\.\./app/src/main/(java|res)' \
    app-food/build.gradle.kts app-market/build.gradle.kts >/dev/null; then
    fail 'Direct legacy source/resource sharing detected'
fi
pass 'A — No source-directory sharing'

# Guard B: the removed monolithic application must not return as a dependency/module.
if find . -name '*.gradle.kts' -not -path '*/build/*' -print0 |
    xargs -0 rg -n 'project\(\s*"?:app"?\s*\)' >/dev/null; then
    fail 'Gradle dependency on legacy :app detected'
fi
if [[ -d app ]] || rg -n 'include\(\s*":app"\s*\)' settings.gradle.kts >/dev/null; then
    fail 'Legacy :app module or registration detected'
fi
pass 'B — No legacy :app module or dependency'

# Guard C: features cannot depend back on the composition root.
if rg -n 'project\(\s*":app-navigation"\s*\)' feature-*/build.gradle.kts >/dev/null; then
    fail 'Feature dependency on :app-navigation detected'
fi
pass 'C — No feature to app-navigation dependency'

# Guard D: established features are siblings; all cross-feature wiring is root-owned.
if rg -n 'project\(\s*":feature-[^"]+"\s*\)' feature-*/build.gradle.kts >/dev/null; then
    fail 'Feature-to-feature Gradle dependency detected'
fi
pass 'D — No feature-to-feature dependency'

# Guard E: core modules cannot point outward to applications/composition/features.
if rg -n 'project\(\s*":(feature-[^"]+|app-navigation|app-food|app-market|app)"\s*\)' \
    core-{model,domain,auth,network,ui}/build.gradle.kts >/dev/null; then
    fail 'Core dependency on an application, navigation, or feature module detected'
fi
pass 'E — Core dependency direction is inward-only'

# Guard F: only application targets may decide whether payment sandbox UI is allowed.
mapfile -t debug_uses < <(rg -l 'BuildConfig\.DEBUG' --glob '*.kt' --glob '!**/build/**' . || true)
for file in "${debug_uses[@]}"; do
    case "$file" in
        ./app-food/src/main/java/com/thinking/foodorder/FoodMainActivity.kt|\
        ./app-market/src/main/java/com/thinking/marketorder/MarketMainActivity.kt) ;;
        *) fail "BuildConfig.DEBUG is not application-bootstrap-owned: $file" ;;
    esac
done
[[ ${#debug_uses[@]} -eq 2 ]] || fail 'Expected exactly Food and Market BuildConfig.DEBUG authorization sites'
pass 'F — Payment sandbox permission is application-owned'

# Guard G: reusable code must receive API configuration through @ApiBaseUrl.
mapfile -t api_url_uses < <(rg -l 'BuildConfig\.API_BASE_URL' --glob '*.kt' --glob '!**/build/**' . || true)
for file in "${api_url_uses[@]}"; do
    case "$file" in
        ./app-food/src/main/java/*|./app-market/src/main/java/*) ;;
        *) fail "Reusable source reads application API BuildConfig: $file" ;;
    esac
done
[[ ${#api_url_uses[@]} -gt 0 ]] || fail 'No application-owned API base URL provider found'
for module in app-food app-market; do
    rg -q '\.orElse\("https://release-api-not-configured\.invalid/"\)' "$module/build.gradle.kts" ||
        fail "$module release API fallback is not the deliberately unusable .invalid URL"
done
pass 'G — API URL BuildConfig ownership is target-local'

# Guard H: Product data implementation and binding have one neutral owner.
mapfile -t product_impls < <(rg -l '^class ProductRepositoryImpl\b' \
    --glob '*.kt' --glob '!**/test/**' --glob '!**/androidTest/**' --glob '!**/build/**' . || true)
[[ ${#product_impls[@]} -eq 1 ]] || fail "Expected one ProductRepositoryImpl, found ${#product_impls[@]}"
[[ ${product_impls[0]} == ./core-network/* ]] || fail "ProductRepositoryImpl has wrong owner: ${product_impls[0]}"
mapfile -t product_bindings < <(rg -l 'bindProductRepository\s*\(' \
    --glob '*.kt' --glob '!**/test/**' --glob '!**/androidTest/**' --glob '!**/build/**' . || true)
[[ ${#product_bindings[@]} -eq 1 ]] || fail "Expected one ProductRepository binding, found ${#product_bindings[@]}"
[[ ${product_bindings[0]} == ./core-network/* ]] || fail "ProductRepository binding has wrong owner: ${product_bindings[0]}"
pass 'H — Product implementation and binding are unique in core-network'

# Guard I: navigation/session coordination has one composition owner.
mapfile -t nav_hosts < <(rg -l '^fun AppNavHost\s*\(' \
    --glob '*.kt' --glob '!**/test/**' --glob '!**/androidTest/**' --glob '!**/build/**' . || true)
mapfile -t session_vms < <(rg -l '^class SessionViewModel\b' \
    --glob '*.kt' --glob '!**/test/**' --glob '!**/androidTest/**' --glob '!**/build/**' . || true)
[[ ${#nav_hosts[@]} -eq 1 && ${nav_hosts[0]} == ./app-navigation/* ]] || fail 'AppNavHost is not uniquely app-navigation-owned'
[[ ${#session_vms[@]} -eq 1 && ${session_vms[0]} == ./app-navigation/* ]] || fail 'SessionViewModel is not uniquely app-navigation-owned'
if rg -n 'import .*AppNavHost' feature-*/src/main --glob '*.kt' >/dev/null; then
    fail 'Feature imports AppNavHost'
fi
pass 'I — Navigation and session ownership is unique'

# Guard J: target channel identity is explicit and immutable at the target boundary.
rg -q 'orderChannel\s*=\s*OrderChannel\.FOOD' \
    app-food/src/main/java/com/thinking/orderapplication/di/AppConfigurationModule.kt ||
    fail 'Food target does not explicitly provide OrderChannel.FOOD'
rg -q 'orderChannel\s*=\s*OrderChannel\.MARKET' \
    app-market/src/main/java/com/thinking/orderapplication/di/AppConfigurationModule.kt ||
    fail 'Market target does not explicitly provide OrderChannel.MARKET'
if rg -n '(MutableStateFlow|mutableStateOf|var)\s*(<OrderChannel>|[^\n=]*OrderChannel)|setOrderChannel|onChannelSelected' \
    app-food/src/main app-market/src/main app-navigation/src/main feature-*/src/main \
    --glob '*.kt' >/dev/null; then
    fail 'Possible mutable/runtime channel selection detected'
fi
pass 'J — FOOD/MARKET channel identity is structurally immutable'

# Guard K: Firebase configuration and SDK ownership stays at application targets.
if rg -n 'firebase-(crashlytics|bom)|com\.google\.(firebase\.crashlytics|gms\.google-services)' \
    core-*/build.gradle.kts feature-*/build.gradle.kts app-navigation/build.gradle.kts >/dev/null; then
    fail 'Firebase/Crashlytics dependency or plugin escaped the application targets'
fi
for module in app-food app-market; do
    rg -q 'alias\(libs\.plugins\.google\.services\)' "$module/build.gradle.kts" ||
        fail "$module does not apply Google Services"
    rg -q 'alias\(libs\.plugins\.firebase\.crashlytics\)' "$module/build.gradle.kts" ||
        fail "$module does not apply Crashlytics"
    rg -q 'implementation\(libs\.firebase\.crashlytics\)' "$module/build.gradle.kts" ||
        fail "$module does not own the Crashlytics SDK"
    rg -q 'manifestPlaceholders\["crashlyticsCollectionEnabled"\] = false' "$module/build.gradle.kts" ||
        fail "$module debug Crashlytics collection is not disabled"
    rg -q 'manifestPlaceholders\["crashlyticsCollectionEnabled"\] = true' "$module/build.gradle.kts" ||
        fail "$module release Crashlytics collection is not enabled"
done
pass 'K — Crashlytics is application-owned with debug collection disabled'

printf 'ARCHITECTURE GUARDS: PASS\n'

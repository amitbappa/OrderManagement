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
    app-food/build.gradle.kts app-market/build.gradle.kts app-customer/build.gradle.kts >/dev/null; then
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
if rg -n 'project\(\s*":(feature-[^"]+|app-navigation|app-food|app-market|app-customer|app)"\s*\)' \
    core-{model,domain,auth,network,ui}/build.gradle.kts >/dev/null; then
    fail 'Core dependency on an application, navigation, or feature module detected'
fi
pass 'E — Core dependency direction is inward-only'

# Guard F: only application targets may decide whether payment sandbox UI is allowed.
mapfile -t debug_uses < <(rg -l 'BuildConfig\.SANDBOX_PAYMENT_ALLOWED' --glob '*.kt' --glob '!**/build/**' . || true)
for file in "${debug_uses[@]}"; do
    case "$file" in
        ./app-food/src/main/java/com/thinking/foodorder/FoodMainActivity.kt|\
        ./app-market/src/main/java/com/thinking/marketorder/MarketMainActivity.kt) ;;
        ./app-customer/src/main/java/com/thinking/customerorder/dev/CustomerMainActivity.kt) ;;
        *) fail "BuildConfig.SANDBOX_PAYMENT_ALLOWED is not application-bootstrap-owned: $file" ;;
    esac
done
[[ ${#debug_uses[@]} -eq 3 ]] || fail 'Expected exactly Food, Market, and Customer BuildConfig.SANDBOX_PAYMENT_ALLOWED authorization sites'
pass 'F — Payment sandbox permission is application-owned'

# Guard G: reusable code must receive API configuration through @ApiBaseUrl.
mapfile -t api_url_uses < <(rg -l 'BuildConfig\.API_BASE_URL' --glob '*.kt' --glob '!**/build/**' . || true)
for file in "${api_url_uses[@]}"; do
    case "$file" in
        ./app-food/src/main/java/*|./app-market/src/main/java/*|./app-customer/src/main/java/*) ;;
        *) fail "Reusable source reads application API BuildConfig: $file" ;;
    esac
done
[[ ${#api_url_uses[@]} -gt 0 ]] || fail 'No application-owned API base URL provider found'
for module in app-food app-market app-customer; do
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
rg -q 'FixedOrderChannelProvider\(OrderChannel\.FOOD\)' \
    app-food/src/main/java/com/thinking/orderapplication/di/AppConfigurationModule.kt ||
    fail 'Food target does not explicitly provide OrderChannel.FOOD'
rg -q 'FixedOrderChannelProvider\(OrderChannel\.MARKET\)' \
    app-market/src/main/java/com/thinking/orderapplication/di/AppConfigurationModule.kt ||
    fail 'Market target does not explicitly provide OrderChannel.MARKET'
if rg -n '(MutableStateFlow|mutableStateOf|var)\s*(<OrderChannel>|[^\n=]*OrderChannel)|setOrderChannel|onChannelSelected' \
    app-food/src/main app-market/src/main \
    --glob '*.kt' >/dev/null; then
    fail 'Possible mutable/runtime channel selection detected'
fi
pass 'J — FOOD/MARKET channel identity is structurally immutable'

# Guard K: Firebase configuration and SDK ownership stays at application targets.
if rg -n 'firebase-(crashlytics|messaging|bom)|com\.google\.(firebase\.crashlytics|firebase\.messaging|gms\.google-services)' \
    core-*/build.gradle.kts feature-*/build.gradle.kts app-navigation/build.gradle.kts >/dev/null; then
    fail 'Firebase dependency or plugin escaped the application targets'
fi
for module in app-food app-market app-customer; do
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
mapfile -t messaging_owners < <(rg -l 'firebase-messaging' app-*/build.gradle.kts || true)
[[ ${#messaging_owners[@]} -eq 1 && ${messaging_owners[0]} == app-customer/build.gradle.kts ]] ||
    fail 'FCM must be owned only by the durable Customer application target'
pass 'K — Firebase SDKs are application-owned; FCM is Customer-only'

# Guard L: runtime selection is neutral and must stop at the UI/navigation boundary.
mapfile -t active_contracts < <(rg -l '^interface ActiveOrderChannel\b' \
    --glob '*.kt' --glob '!**/test/**' --glob '!**/build/**' . || true)
[[ ${#active_contracts[@]} -eq 1 && ${active_contracts[0]} == ./core-domain/* ]] ||
    fail 'ActiveOrderChannel contract is not uniquely core-domain-owned'
mapfile -t active_implementations < <(rg -l '^class DataStoreActiveOrderChannel\b' \
    --glob '*.kt' --glob '!**/test/**' --glob '!**/build/**' . || true)
[[ ${#active_implementations[@]} -eq 1 && ${active_implementations[0]} == ./core-auth/* ]] ||
    fail 'Persisted ActiveOrderChannel implementation is not uniquely core-auth-owned'
if rg -n '(ActiveOrderChannel|AppConfiguration)' \
    core-network/src/main/java/*/thinking/orderapplication/data/repository \
    feature-*/src/main/java/*/thinking/orderapplication/data/repository \
    --glob '*.kt' >/dev/null; then
    fail 'Repository implementation captures runtime/application channel configuration'
fi
if rg -n '(CartRepository|WishlistRepository|StoreRepository|ProductRepository|OrderRepository)' \
    app-navigation/src/main/java/com/thinking/orderapplication/ui/navigation/ChannelSelectionCoordinator.kt >/dev/null; then
    fail 'ChannelSelectionCoordinator owns repository behavior'
fi
pass 'L — Runtime channel state is neutral and repositories remain explicit-channel'

# Guard M: the unified target has its exact durable identity, remains selectable, and owns matching Firebase configuration.
rg -q 'applicationId = "com\.creativemind\.woodenapple"' app-customer/build.gradle.kts ||
    fail 'Customer target does not use the approved durable application identity'
if rg -n 'applicationId = "(com\.thinking\.customerorder\.dev|com\.thinking\.foodorder|com\.thinking\.marketorder)"' \
    app-customer/build.gradle.kts >/dev/null; then
    fail 'Customer target uses a provisional or fixed-target identity'
fi
rg -q 'buildConfigField\("String", "APPLICATION_NAME", "\\"FoodNest\\""\)' app-customer/build.gradle.kts ||
    fail 'Customer BuildConfig application name is not FoodNest'
if rg -n 'ORDER_CHANNEL|FixedOrderChannelProvider|OrderChannelProvider' app-customer --glob '!**/build/**' >/dev/null; then
    fail 'Customer target defines a fake fixed channel'
fi
rg -q '\.orElse\("https://release-api-not-configured\.invalid/"\)' app-customer/build.gradle.kts ||
    fail 'Customer release API fallback is unsafe'
[[ -f app-customer/google-services.json ]] || fail 'Customer Firebase configuration is missing'
jq -e . app-customer/google-services.json >/dev/null || fail 'Customer Firebase configuration is not valid JSON'
[[ $(jq '[.client[] | select(.client_info.android_client_info.package_name == "com.creativemind.woodenapple")] | length' app-customer/google-services.json) -eq 1 ]] ||
    fail 'Customer Firebase configuration does not contain exactly one matching Android client'
if jq -e '[.. | objects | select(has("private_key") or has("private_key_id") or has("client_email"))] | length > 0' app-customer/google-services.json >/dev/null; then
    fail 'Customer Firebase configuration contains service-account/private-key fields'
fi
for pair in 'app-food/google-services.json app-market/google-services.json' \
            'app-food/google-services.json app-customer/google-services.json' \
            'app-market/google-services.json app-customer/google-services.json'; do
    read -r left right <<< "$pair"
    cmp -s "$left" "$right" && fail "Firebase configuration was copied between targets: $left and $right"
done
if rg -n 'firebase-analytics|firebase\.analytics' app-customer --glob '!**/build/**' >/dev/null; then
    fail 'Customer explicitly enables Firebase Analytics'
fi
pass 'M — Customer identity is durable, selectable, API-safe, and Firebase-matched'

# Guard N: unified account filters stay screen-local and entity commerce navigation remains channel-explicit.
if rg -n 'ActiveOrderChannel|AppConfiguration' \
    feature-orders/src/main/java/com/thinking/orderapplication/ui/order/history \
    feature-wishlist/src/main/java/com/thinking/orderapplication/ui/wishlist --glob '*.kt' >/dev/null; then
    fail 'Unified Orders/Wishlist filters capture application or active-commerce configuration'
fi
mapfile -t customer_order_repositories < <(rg -l 'class .*OrderRepositoryImpl|class .*WishlistRepositoryImpl' \
    app-customer feature-* --glob '*.kt' --glob '!**/test/**' --glob '!**/build/**' || true)
for file in "${customer_order_repositories[@]}"; do
    [[ $file != app-customer/* ]] || fail "Customer-specific repository implementation found: $file"
done
rg -q 'item\.orderChannel.*CustomerRoute\.product|CustomerRoute\.product\(item\.orderChannel' \
    app-navigation/src/main/java/com/thinking/orderapplication/ui/navigation/CustomerNavHost.kt ||
    fail 'Unified Wishlist product navigation does not use the item authoritative channel'
pass 'N — Unified account filters are local and entity navigation is channel-authoritative'

# Guard O: hosted authoritative gates retain FoodNest unsigned APK/AAB/mapping evidence without Firebase upload.
for workflow in .github/workflows/android-ci.yml .github/workflows/release-candidate.yml; do
    rg -q "CRASHLYTICS_MAPPING_UPLOAD_ENABLED: 'false'" "$workflow" || fail "$workflow does not explicitly disable Crashlytics mapping upload"
    rg -q 'foodnest-release-unsigned\.apk' "$workflow" || fail "$workflow does not retain the FoodNest APK"
    rg -q 'foodnest-release-unsigned\.aab' "$workflow" || fail "$workflow does not retain the FoodNest AAB"
    rg -q 'foodnest-r8-mapping\.txt' "$workflow" || fail "$workflow does not retain the FoodNest mapping"
done
rg -q ':app-customer:bundleRelease' .github/workflows/android-ci.yml || fail 'Authoritative Android CI does not build the FoodNest AAB'
rg -q ':app-customer:bundleRelease' .github/workflows/release-candidate.yml || fail 'Release candidate does not build the FoodNest AAB'
if rg -n 'uploadCrashlyticsMapping|firebase-analytics|play-services-measurement' .github/workflows >/dev/null; then
    fail 'Hosted workflow enables mapping upload or Analytics integration'
fi
pass 'O — Hosted CI retains unsigned three-target/FoodNest evidence without Crashlytics upload'

# Guard P: account deletion is self-scoped and performs a stronger local reset than logout.
rg -q '@HTTP\(method = "DELETE", path = "api/users/me", hasBody = true\)' \
    core-network/src/main/java/com/thinking/orderapplication/data/remote/api/ProfileApi.kt ||
    fail 'Account deletion is not bound to the authenticated self endpoint'
if rg -n '(deleteAccount|DeleteAccount).*(userId|email|phone)|(userId|email|phone).*(deleteAccount|DeleteAccount)' \
    core-domain core-network feature-profile --glob '*.kt' >/dev/null; then
    fail 'Account deletion accepts an arbitrary identity target'
fi
if rg -n '(SavedStateHandle|preferencesDataStore|DataStore).*password|password.*(SavedStateHandle|preferencesDataStore|DataStore)' \
    core-* feature-* app-navigation --glob '*.kt' >/dev/null; then
    fail 'Password persistence detected'
fi
rg -q 'tokenManager\.clearSession' core-auth/src/main/java/com/thinking/orderapplication/data/local/AccountLocalStateResetImpl.kt &&
    rg -q 'preferences\.remove\(TOKEN_KEY\)' core-auth/src/main/java/com/thinking/orderapplication/data/local/TokenManager.kt ||
    fail 'Account deletion reset does not clear authentication'
rg -q 'paymentSessionStore\.clear\(\)' core-auth/src/main/java/com/thinking/orderapplication/data/local/AccountLocalStateResetImpl.kt ||
    fail 'Account deletion reset does not clear pending payment state'
rg -q 'activeOrderChannel\.clear\(\)' core-auth/src/main/java/com/thinking/orderapplication/data/local/AccountLocalStateResetImpl.kt ||
    fail 'Account deletion reset does not clear active channel state'
rg -q 'authRepository\.logout\(\)' app-navigation/src/main/java/com/thinking/orderapplication/ui/navigation/SessionViewModel.kt ||
    fail 'Ordinary logout no longer has its distinct token-only path'
pass 'P — Account deletion is self-scoped, ephemeral-password, and full-local-reset'

# Guard Q: FoodNest account/session DataStores cannot return through backup or device transfer.
customer_manifest='app-customer/src/main/AndroidManifest.xml'
legacy_backup_rules='app-customer/src/main/res/xml/backup_rules.xml'
modern_backup_rules='app-customer/src/main/res/xml/data_extraction_rules.xml'
rg -q 'android:allowBackup="true"' "$customer_manifest" ||
    fail 'FoodNest explicit backup capability is missing'
rg -q 'android:fullBackupContent="@xml/backup_rules"' "$customer_manifest" ||
    fail 'FoodNest Android 11-and-lower backup rules are not attached'
rg -q 'android:dataExtractionRules="@xml/data_extraction_rules"' "$customer_manifest" ||
    fail 'FoodNest Android 12+ extraction rules are not attached'
[[ -f $legacy_backup_rules && -f $modern_backup_rules ]] ||
    fail 'FoodNest backup rule resources are missing'
for pair in \
    'auth datastore/auth.preferences_pb' \
    'payment_session datastore/payment_session.preferences_pb' \
    'active_order_channel datastore/active_order_channel.preferences_pb' \
    'notification_device datastore/notification_device.preferences_pb'; do
    read -r store file <<< "$pair"
    rg -q "preferencesDataStore\\(name =? ?\"$store\"|preferencesDataStore\\(\"$store\"" core-auth/src/main --glob '*.kt' ||
        fail "Expected DataStore declaration is missing: $store"
    [[ $(rg -c "<exclude domain=\"file\" path=\"$file\"" "$legacy_backup_rules") -eq 1 ]] ||
        fail "$file is not excluded exactly once from legacy backup/transfer"
    [[ $(rg -c "<exclude domain=\"file\" path=\"$file\"" "$modern_backup_rules") -eq 2 ]] ||
        fail "$file is not excluded from both cloud backup and device transfer"
done
pass 'Q — FoodNest account/session DataStores are excluded from backup and transfer'

printf 'ARCHITECTURE GUARDS: PASS\n'

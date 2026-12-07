#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd -- "$SCRIPT_DIR/.." && pwd)"
cd "$REPO_ROOT"

DTO_PACKAGE="com.thinking.orderapplication.data.remote.dto"
CRITICAL_RESPONSE_DTOS=(
    AuthenticationResponseDto
    UserProfileResponseDto
    StoreResponseDto
    CategoryResponseDto
    ProductResponseDto
    ProductVariantResponseDto
    ProductPageResponseDto
    CartResponseDto
    CartItemResponseDto
    AddressResponseDto
    CheckoutPreviewResponseDto
    OrderResponseDto
    OrderPageResponseDto
    OrderSummaryResponseDto
    OrderDetailsResponseDto
    BillingMetadataDto
    BillingDocumentDto
    BillingFrozenDto
    BillingLegalDto
    BillingIssuerDto
    BillingTotalsDto
    WishlistResponseDto
    WishlistItemResponseDto
    ReviewResponseDto
    ProductReviewSummaryResponseDto
    ProfileResponseDto
    PaymentResponseDto
)

verify_module() {
    local module="$1"
    local mapping="$module/build/outputs/mapping/release/mapping.txt"
    local missing=0

    printf '\n==== R8 DTO verification: %s ====\n' "$module"
    if [[ ! -f "$mapping" ]]; then
        printf 'FAIL: missing R8 mapping file: %s\n' "$mapping" >&2
        return 1
    fi

    for dto in "${CRITICAL_RESPONSE_DTOS[@]}"; do
        if grep -Fq "${DTO_PACKAGE}.${dto} -> " "$mapping"; then
            printf 'PASS: %s survives R8\n' "$dto"
        else
            printf 'FAIL: %s is absent from %s\n' "$dto" "$mapping" >&2
            missing=1
        fi
    done

    # All current DTO fields use their Kotlin/source names as Gson JSON names.
    # A field mapping such as "name -> a" means R8 changed the wire contract.
    if awk '
        /^com\.thinking\.orderapplication\.data\.remote\.dto\..* -> / { in_dto=1; next }
        /^[^[:space:]#].* -> / { in_dto=0 }
        in_dto && /^[[:space:]]+[^:]+ [^ (]+ -> / {
            original=$0
            sub(/^[[:space:]]+/, "", original)
            split(original, parts, " -> ")
            split(parts[1], declaration, " ")
            field=declaration[length(declaration)]
            if (parts[2] != field) {
                print "FAIL: DTO field name obfuscated: " $0 > "/dev/stderr"
                failed=1
            }
        }
        END { exit failed }
    ' "$mapping"; then
        printf 'PASS: Gson DTO field names survive R8 unchanged\n'
    else
        missing=1
    fi

    (( missing == 0 )) || return 1
    printf 'PASS: critical Gson response DTO boundary survives R8 for %s\n' "$module"
}

if (( $# == 0 )); then
    modules=(app-food app-market app-customer)
else
    modules=("$@")
fi

for module in "${modules[@]}"; do
    verify_module "$module"
done

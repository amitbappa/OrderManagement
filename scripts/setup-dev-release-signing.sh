#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd -- "$SCRIPT_DIR/.." && pwd)"
KEYSTORE_DIR="$HOME/.android"
KEYSTORE_PATH="$KEYSTORE_DIR/thinking-order-dev-release.jks"
PROPERTIES_PATH="$REPO_ROOT/dev-signing.properties"
KEY_ALIAS="thinking-order-dev"

fail() {
    printf 'Development release signing setup failed: %s\n' "$1" >&2
    exit 1
}

command -v keytool >/dev/null 2>&1 || fail "keytool is not available. Install/use a JDK and try again."
command -v openssl >/dev/null 2>&1 || fail "openssl is required to generate a strong local-only password."

if [[ -e "$KEYSTORE_PATH" || -e "$PROPERTIES_PATH" ]]; then
    if [[ -f "$KEYSTORE_PATH" && -f "$PROPERTIES_PATH" ]]; then
        chmod 600 "$PROPERTIES_PATH" 2>/dev/null || true
        printf 'Development release signing is already configured. Existing files were not overwritten.\n'
        printf 'Keystore: %s\n' "$KEYSTORE_PATH"
        printf 'Build: ./gradlew :app-food:assembleRelease :app-market:assembleRelease\n'
        exit 0
    fi
    fail "Only one signing file exists. Resolve $KEYSTORE_PATH and $PROPERTIES_PATH manually; nothing was overwritten."
fi

mkdir -p "$KEYSTORE_DIR"
password="$(openssl rand -base64 36 | tr -d '\n')"

keytool -genkeypair \
    -keystore "$KEYSTORE_PATH" \
    -storepass "$password" \
    -keypass "$password" \
    -alias "$KEY_ALIAS" \
    -keyalg RSA \
    -keysize 3072 \
    -validity 3650 \
    -dname "CN=Thinking Order Development, OU=Development Only, O=Local Development, C=IN" \
    -noprompt >/dev/null

umask 077
{
    printf 'storeFile=%s\n' "$KEYSTORE_PATH"
    printf 'storePassword=%s\n' "$password"
    printf 'keyAlias=%s\n' "$KEY_ALIAS"
    printf 'keyPassword=%s\n' "$password"
} > "$PROPERTIES_PATH"
chmod 600 "$PROPERTIES_PATH" 2>/dev/null || true
unset password

printf 'Development-only release signing configured successfully.\n'
printf 'Keystore: %s\n' "$KEYSTORE_PATH"
printf 'Properties: %s (Git-ignored, local only)\n' "$PROPERTIES_PATH"
printf 'Build: ./gradlew :app-food:assembleRelease :app-market:assembleRelease\n'
printf 'WARNING: Do not use this key for Google Play production signing.\n'

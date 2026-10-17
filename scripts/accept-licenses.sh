#!/usr/bin/env bash
set -euo pipefail

# Script para aceptar automaticamente las licencias de Android SDK
SDK_DIR="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-$HOME/Android/Sdk}}"

if [[ -f "$SDK_DIR/../local.properties" ]]; then
    CUSTOM_SDK="$(grep -E '^sdk.dir=' "$SDK_DIR/../local.properties" | cut -d'=' -f2 || true)"
    if [[ -n "$CUSTOM_SDK" && -d "$CUSTOM_SDK" ]]; then
        SDK_DIR="$CUSTOM_SDK"
    fi
fi

LICENSES_DIR="$SDK_DIR/licenses"
mkdir -p "$LICENSES_DIR"

# android-sdk-license
cat << 'EOF' > "$LICENSES_DIR/android-sdk-license"
8933bad161af4178b1185d1a37fbf41ea5269c55
d56f5187479451eabf01fb78af6dfcb131a6481e
24333f8a63b6825ea9c5514f83c2829b004d1fee
EOF

# android-sdk-preview-license
cat << 'EOF' > "$LICENSES_DIR/android-sdk-preview-license"
84831b9409646a2a0c49b6b7724eb48b0288beee
EOF

# android-googletv-license
cat << 'EOF' > "$LICENSES_DIR/android-googletv-license"
601085b94cd77f6b54932335f08370776ce83b0d
EOF

# android-sdk-arm-dbt-license
cat << 'EOF' > "$LICENSES_DIR/android-sdk-arm-dbt-license"
859f317696f67ef3d7f30a50a5560e7834b43903
EOF

echo "Licencias de Android SDK configuradas correctamente en $LICENSES_DIR"

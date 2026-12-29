#!/usr/bin/env bash
set -euo pipefail

# Script de compilacion multi-arquitectura para Syncthing Core en Android
# Soporte para arquitecturas de 32-bit (armeabi-v7a, x86) y 64-bit (arm64-v8a, x86_64)

PROJECT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
CORE_DIR="$PROJECT_DIR/syncthing-core"
JNILIBS_DIR="$PROJECT_DIR/android/app/src/main/jniLibs"
SYNCTHING_VERSION="${SYNCTHING_VERSION:-v2.1.7-rc.2}"
MIN_SDK=21

if [[ ! -d "$CORE_DIR" ]]; then
    echo "Clonando repositorio oficial de Syncthing ($SYNCTHING_VERSION) en $CORE_DIR..."
    git clone --depth 1 --branch "$SYNCTHING_VERSION" https://github.com/syncthing/syncthing.git "$CORE_DIR"
fi

if [[ -z "${ANDROID_NDK_HOME:-}" ]]; then
    if ls -d "$PROJECT_DIR/ndk/android-ndk-"* 1>/dev/null 2>&1; then
        ANDROID_NDK_HOME="$(find "$PROJECT_DIR/ndk" -maxdepth 1 -name "android-ndk-*" | sort -V | tail -n 1)"
        export ANDROID_NDK_HOME
    elif [[ -d "$HOME/Android/Sdk/ndk" ]]; then
        ANDROID_NDK_HOME="$(find "$HOME/Android/Sdk/ndk" -maxdepth 1 -mindepth 1 | sort -V | tail -n 1)"
        export ANDROID_NDK_HOME
    elif ls -d "$HOME/Android/android-ndk-"* 1>/dev/null 2>&1; then
        ANDROID_NDK_HOME="$(find "$HOME/Android" -maxdepth 1 -name "android-ndk-*" | sort -V | tail -n 1)"
        export ANDROID_NDK_HOME
    elif [[ -d "/opt/android-ndk" ]]; then
        export ANDROID_NDK_HOME="/opt/android-ndk"
    fi
fi

if [[ -z "${ANDROID_NDK_HOME:-}" || ! -d "$ANDROID_NDK_HOME" ]]; then
    echo "ERROR: La variable ANDROID_NDK_HOME no esta definida o no existe."
    echo "Instala el NDK en ~/Android/Sdk/ndk o exporta ANDROID_NDK_HOME=/ruta/al/ndk"
    exit 1
fi

TOOLCHAIN_BIN="$ANDROID_NDK_HOME/toolchains/llvm/prebuilt/linux-x86_64/bin"

if [[ ! -d "$TOOLCHAIN_BIN" ]]; then
    echo "ERROR: Toolchain de LLVM no encontrado en $TOOLCHAIN_BIN"
    exit 1
fi

echo "=== Configurando entorno de compilacion ==="
echo "Syncthing Core: $CORE_DIR"
echo "Destino jniLibs: $JNILIBS_DIR"
echo "NDK: $ANDROID_NDK_HOME"
echo "Min SDK: $MIN_SDK"

# Lista de objetivos: GOARCH, GOARM, ABI_DIR, CC_PREFIX
TARGETS=(
    "arm64::arm64-v8a:aarch64-linux-android"
    "arm:7:armeabi-v7a:armv7a-linux-androideabi"
    "amd64::x86_64:x86_64-linux-android"
    "386::x86:i686-linux-android"
)

mkdir -p "$JNILIBS_DIR"

cd "$CORE_DIR"

echo "Compilando herramienta de construccion build-tool para host Linux..."
go build -o "$CORE_DIR/build-tool" build.go

for TARGET in "${TARGETS[@]}"; do
    IFS=":" read -r GOARCH GOARM ABI_DIR CC_PREFIX <<< "$TARGET"
    echo ""
    echo ">>> Compilando para arquitectura: $ABI_DIR (GOARCH=$GOARCH) <<<"

    CC_BIN="$TOOLCHAIN_BIN/${CC_PREFIX}${MIN_SDK}-clang"
    if [[ ! -f "$CC_BIN" ]]; then
        echo "ERROR: Compilador C no encontrado: $CC_BIN"
        exit 1
    fi

    TARGET_OUT_DIR="$JNILIBS_DIR/$ABI_DIR"
    mkdir -p "$TARGET_OUT_DIR"

    export CGO_ENABLED=1
    export EXTRA_LDFLAGS="-checklinkname=0 -extldflags -Wl,-z,max-page-size=16384"
    if [[ -n "$GOARM" ]]; then
        export GOARM="$GOARM"
    else
        unset GOARM
    fi

    "$CORE_DIR/build-tool" -goos android -goarch "$GOARCH" -cc "$CC_BIN" -version "$SYNCTHING_VERSION" -no-upgrade build

    # Copiar el binario generado como libsyncthingnative.so
    if [[ -f "$CORE_DIR/syncthing" ]]; then
        mv "$CORE_DIR/syncthing" "$TARGET_OUT_DIR/libsyncthingnative.so"
        chmod +x "$TARGET_OUT_DIR/libsyncthingnative.so"
        echo "Exito: $TARGET_OUT_DIR/libsyncthingnative.so generado correctamente."
    else
        echo "ERROR: No se encontro el archivo compilado en $CORE_DIR/syncthing"
        exit 1
    fi
done

rm -f "$CORE_DIR/build-tool"

echo ""
echo "=== Compilacion multi-ABI completada exitosamente ==="
ls -lh "$JNILIBS_DIR"/*

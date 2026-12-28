# Stack & Legacy Compatibility (`minSdk 21`)

NeoSyncthing is intentionally engineered to run smoothly on **Android 5.0 Lollipop (`API 21`) through Android 15 (`API 35`)**—spanning more than a decade of phones and tablets, including 32-bit ARM devices.

> **Core Philosophy:** Older Android hardware is often repurposed as always-on home sync nodes, photo backups, or secondary tablets. Dropping `API 21–23` just to chase the latest Compose BOM would lock out perfectly capable devices.

---

## Why the Stack Is Intentionally Pinned

| Component | Pinned Version | Why We Keep It Here |
| :--- | :--- | :--- |
| **`minSdk`** | `21` (Android 5.0) | Covers legacy phones and 32-bit tablets instead of cutting off at Android 6.0/7.0 (`API 23/24`). |
| **`targetSdk` / `compileSdk`** | `35` (Android 15) | Meets modern Google Play & Android 15 requirements without raising `minSdk`. |
| **AGP / Kotlin** | `8.7.3` / `2.0.21` | Battle-tested toolchain supported by F-Droid build servers without bleeding-edge Gradle 9 breaks. |
| **Compose BOM / Material 3** | `2024.12.01` / `1.3.1` | Newer 2025–2026 AndroidX/Compose releases raise their minimum AAR `minSdk` to `23` or `24`, which would force dropping Android 5.0–5.1. |
| **`desugar_jdk_libs`** | `2.1.5` | Backports `java.time` and modern JDK APIs cleanly down to `API 21`, including inside Ktor/OkHttp dependencies. |
| **Ktor / OkHttp** | `3.0.3` | Reliable loopback HTTP client & event long-polling without pulling newer Android API requirements. |

---

## Multi-ABI & 16 KB Page-Size Support

Unlike apps that ship only 64-bit binaries, NeoSyncthing compiles the official **Syncthing v2 Go core** (`libsyncthingnative.so`) for all 4 architectures using NDK r26c targeting `API 21`:

| ABI | Target Devices | NDK Compiler |
| :--- | :--- | :--- |
| `arm64-v8a` | Modern 64-bit phones & tablets | `aarch64-linux-android21-clang` |
| `armeabi-v7a` | Legacy 32-bit ARM phones & tablets | `armv7a-linux-androideabi21-clang` |
| `x86_64` | Modern emulators & 64-bit Intel/AMD | `x86_64-linux-android21-clang` |
| `x86` | Legacy 32-bit emulators & tablets | `i686-linux-android21-clang` |

Every binary is linked with `-Wl,-z,max-page-size=16384`, satisfying **Android 15's 16 KB memory page** requirement while remaining 100% compatible with 4 KB kernels on older devices.

---

## Runtime Safeguards for Old Devices

- **Platform API Guards:** Calls introduced after API 21 (such as `Process.isAlive()`, `ConnectivityManager.activeNetwork`, and `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`) are gated behind `Build.VERSION.SDK_INT` checks with clean fallbacks (verified with 0 `NewApi` Lint errors).
- **Low-RAM Optimization:** UI state models use `@Immutable` for Compose recomposition skipping, `LazyColumn` lists use stable `key`s, and performance profiles let users disable live activity history on low-end SoCs.
- **No Cloud / No Play Services:** Zero dependency on Google Play Services or proprietary telemetry SDKs, keeping RAM footprint low and F-Droid compatibility 100% intact.

---

## What *Can* Be Upgraded Safely

Keeping `minSdk 21` does **not** mean stagnating:

- **Syncthing Go Core (`v2.1.7-rc.2`+):** Completely decoupled from AndroidX/Compose; upgrades independently.
- **Security & Desugaring Patches:** `desugar_jdk_libs` and patch-level toolchain updates that preserve `API 21` compatibility.

# NeoSyncthing (Syncthing Android Modern Native Client)

A lightweight and native Syncthing client for Android built with **Jetpack Compose** and **Material Design 3 (Material You)**. It packages the official Go core binary compiled for modern and legacy architectures, adapted to the requirements of **Android 14+** (including 16 KB page-size alignment for Android 15), and is compatible with Google Play distribution via Android App Bundle (`.aab`).

---

## Key Features

* **Modern User Interface:**
  * 100% designed in Jetpack Compose adopting Material 3 components.
  * Dynamic color palette matching the system wallpaper (Dynamic Color / Material You) with support for light and dark themes.
  * Global status card (*Hero Card*) displaying real-time upload/download speeds, overall progress, master pause/resume control, and per-folder last sync timestamps.
  * Real-time transfer log (*Activity Log*) with advanced filters (All, Completed, In Progress, Errors, Conflicts).

* **Decoupled and Secure Architecture:**
  * **No protocol reimplementation:** the official Go core (`libsyncthingnative.so`) runs as a high-performance native ELF binary extracted to `nativeLibraryDir`.
  * Asynchronous communication via a local HTTP client (Ktor + OkHttp) consuming the REST API and events on loopback (`127.0.0.1:<port>`).
  * Configuration invariant: atomic updates using `PATCH` to prevent accidental overwrites.
  * Single reactive repository (`SyncthingRepository`) that exposes `StateFlow` to the UI and manages event long-polling loops.

* **Hardened Local Security:**
  * **API Key Isolation:** Injected via the `STGUIAPIKEY` environment variable instead of CLI arguments, preventing exposure in `/proc/<pid>/cmdline` or logcat.
  * **Automatic GUI Authentication:** Automatically generates a cryptographically secure 32-character password (`neosyncthing` + bcrypt) on startup to prevent untrusted local apps from controlling the REST API or Web UI.
  * Web UI access dialog with copy protection flagged as sensitive content on the clipboard (Android 13+).
  * Cleartext traffic restricted strictly to `127.0.0.1` and `localhost` in `network_security_config.xml`.

* **Foreground Service and Lifecycle (Android 14+):**
  * `ForegroundService` of type `dataSync` with a low-priority persistent notification channel.
  * Smart synchronization rules: configurable conditions to sync only on Wi-Fi/Ethernet and/or while charging.
  * Secure `WakeLock` management (`PARTIAL_WAKE_LOCK` with a safety timeout) and auto-start via `BootReceiver` (`BOOT_COMPLETED` and `MY_PACKAGE_REPLACED`).
  * Dynamic port binding (defaults to 8384, with automatic fallback to 8385 if busy) and automatic cleanup of orphan processes and lock files (`syncthing.lock`).

* **Advanced File and Storage Management:**
  * Structured declaration of `MANAGE_EXTERNAL_STORAGE` allowing bidirectional sync on real POSIX filesystem paths without SAF performance bottlenecks.
  * Native file explorer integration via `FileOpener` (precise subpath URI resolution with `DocumentsContract`).
  * Sync conflict management (`.sync-conflict-*`) and trash/version manager (`.stversions`) with file restoration.
  * Exclusion patterns editor (`.stignore`) and assisted folder selector.

* **Device Management and Invitations:**
  * QR code generation and scanning for quick device pairing (ZXing).
  * Deep link support (`…/pair?id=&name=`) for single-tap device pairing.
  * Local network device discovery.
  * Review modals for incoming folder and device invitations with dedicated high-priority notifications.

* **Multi-ABI Compatibility and 16 KB Memory Pages:**
  * `arm64-v8a`: Modern 64-bit devices (primary target).
  * `armeabi-v7a`: Legacy 32-bit devices (older phones and tablets).
  * `x86_64`: Modern emulators and 64-bit Intel/AMD devices.
  * `x86`: Emulators and legacy 32-bit devices.
  * Linked with `-Wl,-z,max-page-size=16384` complying with Android 15's 16 KB page-size requirement.

* **Android Version Support:**
  * `minSdk: 21` (Android 5.0 Lollipop) with *core library desugaring* (`desugar_jdk_libs`) for backward compatibility with `java.time`.
  * `targetSdk: 35` (Android 15) complying with current Google Play Store guidelines.

---

## Repository Structure

```text
syncthing-android/
├── syncthing-core/    # Official Syncthing source code (Go, cloned on demand)
├── scripts/           # Automation and multi-ABI cross-compilation scripts
│   └── build-native.sh
├── docs/              # Comprehensive technical documentation (see index below)
├── Makefile           # Centralized task automation
└── android/           # Android project (Gradle + Kotlin + Jetpack Compose)
    ├── app/
    │   ├── src/main/
    │   │   ├── java/net/syncthing/android/
    │   │   │   ├── SyncthingApp.kt
    │   │   │   ├── data/       # Reactive repository, REST client (Ktor), models and activity log
    │   │   │   ├── service/    # ForegroundService, SyncthingRunner, receivers and rules
    │   │   │   └── ui/         # Compose screens, reusable components and theme
    │   │   └── jniLibs/        # Precompiled ELF binaries (arm64, armeabi-v7a, x86_64, x86)
    │   └── build.gradle.kts
    ├── gradle/
    │   └── libs.versions.toml  # Centralized dependency catalog
    └── gradlew
```

---

## Build Workflow with Makefile

The repository includes a centralized `Makefile` at the root to automate environment setup, Go native core compilation, and Android package generation:

### 1. Environment Setup and Native Engine

* **Verify tools and prepare environment (Go, JDK 21, Android SDK/NDK):**
  ```bash
  make setup
  ```

* **Build multi-ABI native binaries (`libsyncthingnative.so` for all 4 architectures):**
  ```bash
  make build-native
  ```

* **Inspect project and binary status:**
  ```bash
  make status
  ```

### 2. APK and Bundle Generation

* **Build development APK (Debug with `.debug` suffix):**
  ```bash
  make apk
  # or: make apk-debug
  ```

* **Build optimized Release APK (R8/ProGuard enabled):**
  ```bash
  make apk-release
  ```

* **Generate Android App Bundle (`.aab`) for Google Play:**
  ```bash
  make bundle
  # or: make aab
  ```

### 3. Testing and Deployment (ADB)

* **Install APK on a connected device or emulator:**
  ```bash
  make install
  ```

* **Install and launch the application:**
  ```bash
  make run
  ```

* **Inspect filtered real-time logs (logcat):**
  ```bash
  make logs
  ```

* **Run JVM unit test suite:**
  ```bash
  make test
  ```

* **Run static code analysis with Android Lint:**
  ```bash
  make lint
  ```

---

## Technical Documentation

For in-depth details on design decisions, API contracts, and internal architecture, refer to the documents in [`docs/`](docs/README.md):

| Document | Description |
| :--- | :--- |
| [ARCHITECTURE.md](docs/ARCHITECTURE.md) | Architectural layers, unidirectional data flow, Mermaid diagrams, and reactive cycle. |
| [COMPONENT_MAP.md](docs/COMPONENT_MAP.md) | Detailed index of screens, dialogs, UI components, and service classes. |
| [NATIVE_ENGINE.md](docs/NATIVE_ENGINE.md) | Go process lifecycle, `SyncthingRunner`, CLI execution flags, ports, and performance profiles. |
| [REST_API.md](docs/REST_API.md) | Consumed endpoints, long-polling events, and the atomic `PUT` vs `PATCH` invariant. |
| [FEATURES.md](docs/FEATURES.md) | Functional breakdown of every screen, dialog, and their backend endpoint mappings. |
| [SECURITY.md](docs/SECURITY.md) | Permissions model, Web UI credential protection, API key isolation, and local network attack surface. |
| [BUILD_AND_RELEASE.md](docs/BUILD_AND_RELEASE.md) | Toolchain prerequisites, Clang/NDK cross-compilation, 16 KB page-size alignment, and signing. |
| [I18N.md](docs/I18N.md) | Internationalization guide, conventions, and instructions for adding new languages. |
| [KNOWN_ISSUES.md](docs/KNOWN_ISSUES.md) | Resolved issues log, pending validations, and technical debt roadmap. |
| [DESIGN_GUIDE.md](docs/DESIGN_GUIDE.md) | UI/UX design guidelines, Material 3 design tokens, and visual components. |

---

## Contributing

Contributions are welcome! Please read our [Contributing Guide](CONTRIBUTING.md) for details on code style, architecture conventions, environment setup, and the pull request process.


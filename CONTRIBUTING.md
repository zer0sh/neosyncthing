# Contributing to NeoSyncthing

Thank you for your interest in contributing to **NeoSyncthing**! This document provides instructions and guidelines for setting up your development environment, understanding our architectural principles, writing clean code, running tests, and submitting contributions.

---

## Table of Contents

1. [Code of Conduct](#code-of-conduct)
2. [Getting Started & Prerequisites](#getting-started--prerequisites)
3. [Development Workflow](#development-workflow)
4. [Architecture & Coding Guidelines](#architecture--coding-guidelines)
5. [Testing & Quality Checks](#testing--quality-checks)
6. [Internationalization (i18n)](#internationalization-i18n)
7. [Commit Conventions](#commit-conventions)
8. [Submitting a Pull Request](#submitting-a-pull-request)

---

## Code of Conduct

We are committed to providing a welcoming, inclusive, and harassment-free environment for everyone. Please be respectful, considerate, and constructive in all interactions within the community and issue tracker.

---

## Getting Started & Prerequisites

### Required Tools

| Tool | Recommended Version | Purpose / Notes |
| :--- | :--- | :--- |
| **JDK** | **JDK 21** (full JDK with `javac`) | Required by Gradle 8.11.1 & AGP 8.7.3. A JRE is not sufficient. |
| **Android SDK** | Platform 35, Build-tools 34+ | Android development toolchain. |
| **Android NDK** | **r26c** | Required only if cross-compiling the native Go core. |
| **Go** | **1.23+** | Required only if cross-compiling the native Go core. |
| **ADB** | Latest | For deploying and inspecting on real devices/emulators. |

### Environment Setup

1. **Clone the repository:**
   ```bash
   git clone https://github.com/your-username/syncthing-android.git
   cd syncthing-android
   ```

2. **Automated setup via Makefile:**
   ```bash
   make setup
   ```
   This will verify that Go and Java are installed, configure `android/local.properties` with your Android SDK path, and accept necessary SDK licenses.

3. **Obtain or build native binaries:**
   Precompiled native core binaries reside in `android/app/src/main/jniLibs/`. If you need to rebuild the Go core for all 4 architectures (`arm64-v8a`, `armeabi-v7a`, `x86_64`, `x86`):
   ```bash
   make build-native
   ```

4. **Verify environment and binary status:**
   ```bash
   make status
   ```

---

## Development Workflow

We use a root `Makefile` to streamline common development tasks:

```bash
# Build & Run
make apk            # Compiles debug APK (with applicationIdSuffix: .debug)
make install        # Installs debug APK on the connected device/emulator
make run            # Installs and launches the application via ADB
make logs           # Displays live filtered logcat output for the app

# Quality Assurance
make test           # Runs JVM unit tests (JUnit 4)
make lint           # Runs Android Lint static code analysis

# Packaging
make apk-release    # Generates release APK with R8/ProGuard enabled
make bundle         # Builds Android App Bundle (.aab) for Google Play Store

# Cleanup
make clean          # Cleans Gradle build artifacts
make clean-all      # Cleans Gradle, cache, and jniLibs binaries
```

---

## Architecture & Coding Guidelines

Before making changes, familiarize yourself with our documentation in [`docs/`](docs/README.md), particularly [ARCHITECTURE.md](docs/ARCHITECTURE.md) and [REST_API.md](docs/REST_API.md).

### 1. Presentation Layer (UI)
- **100% Jetpack Compose:** We do not use legacy XML layouts or View-based dialogs.
- **Material 3 Design Tokens:** Follow Material You / Material Design 3 guidelines. Always use semantic color tokens from `MaterialTheme.colorScheme` (e.g., `surfaceContainer`, `primary`, `onSurfaceVariant`) instead of hardcoded hex colors.
- **Dynamic Color Support:** The app dynamically adapts to user wallpapers on Android 12+ while supporting explicit Light/Dark/AMOLED themes.
- **State Hoisting:** Compose components should be mostly stateless, receiving state and emitting events via callbacks.

### 2. State & Data Layer
- **Single Repository Pattern:** `SyncthingRepository` is a singleton hosted on `SyncthingApp.instance`. It handles event long-polling and exposes UI models via `StateFlow`.
- **Pure Domain Logic:** Keep data transformations and domain logic in pure Kotlin classes (`data/ConfigJson.kt`, `data/activity/`, etc.) without Android dependencies so they remain fast and unit-testable on the JVM.
- **REST API Invariant (`PATCH` over `PUT`):** When modifying configuration on the Syncthing daemon, **always use `PATCH` endpoints** (`/rest/config/...`). Never perform blanket `PUT` operations that could accidentally overwrite parallel configuration changes made by the user or the daemon.
- **Non-throwing API Client:** Methods in `SyncthingApi` should return `Result<T>` or `Boolean` and catch networking exceptions internally.

### 3. Background Service & Lifecycle
- `SyncthingService` is a `ForegroundService` of type `dataSync`. Respect Android 14+ background execution restrictions.
- Avoid passing sensitive parameters (such as API keys) via CLI arguments; use environment variables (`STGUIAPIKEY`) or secure IPC.
- All cleartext local HTTP traffic must strictly target `127.0.0.1` and `localhost` as enforced by `network_security_config.xml`.

### 4. Compatibility (`minSdk 21`, `targetSdk 35`)
- Desugaring is enabled via `desugar_jdk_libs` for `java.time`.
- Platform APIs newer than API 21 must be protected with `if (Build.VERSION.SDK_INT >= ...)` guards.
- Verify with `make lint` that zero `NewApi` violations are introduced.

---

## Testing & Quality Checks

All contributions must pass automated tests and static analysis:

1. **Unit Tests:**
   ```bash
   make test
   ```
   Add unit tests in `android/app/src/test/` for any new business logic, data models, or utility functions.

2. **Android Lint:**
   ```bash
   make lint
   ```
   Lint must complete with 0 errors. Warnings should be minimized or addressed where applicable.

3. **Manual Verification:**
   Before submitting, test your changes on an Android emulator or physical device using:
   ```bash
   make run
   ```

---

## Internationalization (i18n)

NeoSyncthing supports multiple languages:
- **Base language:** English (`android/app/src/main/res/values/strings.xml`)
- **Spanish translation:** `android/app/src/main/res/values-es/strings.xml`

Guidelines:
- Never hardcode user-facing strings in Kotlin / Compose files. Always use `stringResource(R.string.your_key)`.
- Use descriptive `snake_case` resource names (e.g., `folder_item_action_pause`, `settings_theme_title`).
- Whenever you introduce or modify a string key in `values/strings.xml`, provide the corresponding entry in `values-es/strings.xml`. See [docs/I18N.md](docs/I18N.md) for full conventions.

---

## Commit Conventions

We follow the [Conventional Commits](https://www.conventionalcommits.org/) specification:

```text
<type>(<scope>): <subject>
```

### Common Types:
- `feat`: A new feature or capability.
- `fix`: A bug fix.
- `docs`: Documentation updates or additions.
- `style`: Formatting, missing semicolons, or UI polish with no logic changes.
- `refactor`: Code restructuring without modifying behavior.
- `test`: Adding or updating test cases.
- `chore`: Maintenance tasks, dependency updates, or build scripts.

### Examples:
- `feat(ui): add live conflict resolution dialog`
- `fix(service): prevent orphan daemon process on unexpected crash`
- `docs(readme): add contributing guide link`
- `refactor(api): migrate folder mutation to patch endpoint`

---

## Submitting a Pull Request

1. **Create a topic branch:**
   ```bash
   git checkout -b feature/my-new-feature
   ```
2. **Make your changes:** Follow the code and architectural guidelines above.
3. **Run tests and lint:**
   ```bash
   make test
   make lint
   ```
4. **Commit using Conventional Commits:**
   ```bash
   git commit -m "feat(scope): concise description of change"
   ```
5. **Push to your fork and open a Pull Request:**
   - Provide a clear summary of what the PR changes and why.
   - Reference any relevant issues (e.g., `Fixes #123` or `Closes #45`).
   - Include before/after screenshots or screen recordings for visual UI changes.

Thank you for helping make NeoSyncthing better!


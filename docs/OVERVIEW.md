# NeoSyncthing — Developer Overview

**NeoSyncthing** (`net.neosyncthing.android`) is a native Android client for **Syncthing v2** built with **Kotlin**, **Jetpack Compose (Material 3)**, and **Ktor**, running the unmodified official Go core (`libsyncthingnative.so`) inside an Android `dataSync` Foreground Service.

> **Design Principle:** Zero protocol reimplementation. The Android app manages lifecycle, permissions, power/network rules, and UI while delegating all P2P sync, TLS, and indexing to the official Syncthing Go engine over loopback (`127.0.0.1`).

---

## High-Level Architecture

```mermaid
flowchart LR
    UI["Jetpack Compose UI (Material 3)"] --> Repo["SyncthingRepository (StateFlow)"]
    Repo -->|REST PATCH / GET| Ktor["Ktor + OkHttp (127.0.0.1)"]
    Ktor -->|HTTP + STGUIAPIKEY| Core["libsyncthingnative.so (Go Core)"]
    Service["SyncthingService (dataSync)"] -->|ProcessBuilder + Rules| Core
```

---

## Explore the Documentation

<div class="doc-cards">
  <a class="doc-card" href="ARCHITECTURE.md">
    <strong>Architecture &rarr;</strong>
    <span>Layers (data/, service/, ui/), reactive StateFlow cycle, and navigation structure.</span>
  </a>
  <a class="doc-card" href="NATIVE_ENGINE.md">
    <strong>Native Engine &rarr;</strong>
    <span>Go binary lifecycle, SyncthingRunner, CLI flags, ports, and performance profiles.</span>
  </a>
  <a class="doc-card" href="REST_API.md">
    <strong>REST API &rarr;</strong>
    <span>Consumed endpoints, /rest/events long-polling, and the atomic PATCH invariant.</span>
  </a>
  <a class="doc-card" href="SECURITY.md">
    <strong>Security Model &rarr;</strong>
    <span>Permissions, STGUIAPIKEY isolation, auto-generated Web UI auth, and loopback rules.</span>
  </a>
  <a class="doc-card" href="BUILD_AND_RELEASE.md">
    <strong>Build &amp; Release &rarr;</strong>
    <span>Toolchain, minSdk 21 policy, Makefile targets, signing, and play/fdroid flavors.</span>
  </a>
  <a class="doc-card" href="STACK_COMPATIBILITY.md">
    <strong>Stack &amp; Legacy Support &rarr;</strong>
    <span>Why we pin Compose/AGP to preserve Android 5.0 (API 21) &amp; 32-bit device support.</span>
  </a>
  <a class="doc-card" href="I18N.md">
    <strong>Internationalization &rarr;</strong>
    <span>Modular strings_*.xml layout, plural rules, and how to add new languages.</span>
  </a>
</div>

---

## Tech Stack at a Glance

| Layer | Technology | Notes |
| :--- | :--- | :--- |
| **UI** | Jetpack Compose + Material 3 | Dynamic Color, Light, Dark &amp; True AMOLED |
| **Networking** | Ktor `3.0.3` + OkHttp + `kotlinx.serialization` | Loopback-only (`127.0.0.1`) |
| **Core Engine** | Official Syncthing v2 (`v2.1.7-rc.2`) | Compiled for `arm64-v8a`, `armeabi-v7a`, `x86_64`, `x86` (16 KB aligned) |
| **SDK Range** | `minSdk 21` (Android 5.0) – `targetSdk 35` (Android 15) | Core library desugaring enabled for `java.time` |

---

## Quick Start for Contributors

```bash
# 1. Verify Go/JDK, configure SDK licenses, and compile native Go binaries
make deps

# 2. Run JVM unit tests & Android Lint
make test && make lint

# 3. Build F-Droid / Play Release APKs (output to builds/)
make apk-fdroid
make apk-release
```

See [CONTRIBUTING.md](https://github.com/zer0sh/neosyncthing/blob/main/CONTRIBUTING.md) for code style and pull request guidelines.

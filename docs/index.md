# NeoSyncthing

> 🇺🇸 **English** | [🇪🇸 Español](es/index.md)

![NeoSyncthing Banner](assets/screenshots/Banner.jpeg)

**NeoSyncthing** is a lightweight, native **Syncthing** client for Android built with **Jetpack Compose** and **Material Design 3 (Material You)**, powered by the official Syncthing Go core (`libsyncthingnative.so`).

---

## What it does

- **Peer-to-Peer File Sync**: Continuously synchronizes folders directly between your Android device, PC, NAS, or server—without cloud intermediaries or third-party servers.
- **Official Syncthing v2 Core**: Runs the unmodified Go engine inside an Android `dataSync` Foreground Service on loopback (`127.0.0.1`), using atomic `PATCH` REST calls and real-time event long-polling.
- **Modern Material 3 UI**: Dynamic Color (Material You), Light / Dark / True AMOLED themes, real-time Hero status card, and a live transfer activity log with filters.
- **Smart Battery & Network Rules**: Sync only on Wi-Fi/Ethernet and/or while charging, with selectable performance profiles.
- **Full Storage & Conflict Control**: Real POSIX filesystem sync (`MANAGE_EXTERNAL_STORAGE`), QR code pairing, conflict and `.stversions` trash managers, and `.stignore` editor.
- **Hardened Local Security**: `STGUIAPIKEY` passed via process environment, auto-generated Web UI credentials on startup, and cleartext traffic restricted strictly to loopback.
- **Broad Compatibility**: Supports **Android 5.0+ (`minSdk 21`)** through **Android 15 (`targetSdk 35`)** across `arm64-v8a`, `armeabi-v7a`, `x86_64`, and `x86` with 16 KB ELF page-size alignment.

---

## Quick Links

- [Screenshots Gallery](GALLERY.md)
- [Architecture](ARCHITECTURE.md)
- [Build & Release](BUILD_AND_RELEASE.md)
- [Security Model](SECURITY.md)
- [GitHub Repository](https://github.com/zer0sh/neosyncthing)

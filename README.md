# NeoSyncthing

![NeoSyncthing Banner](docs/assets/screenshots/Banner.jpeg)

A lightweight, native **Syncthing** client for Android built with **Jetpack Compose** and **Material Design 3 (Material You)**, running the official Go core (`libsyncthingnative.so`) for modern 64-bit and legacy 32-bit devices (**Android 5.0+ / API 21–35**).

---

## Highlights

- **Modern Material 3 UI**: Dynamic Color (Material You), Light/Dark/AMOLED themes, real-time Hero status card, and live transfer activity log with filters.
- **Official Go Core**: Runs `libsyncthingnative.so` as a `dataSync` Foreground Service on loopback (`127.0.0.1`), using atomic `PATCH` REST calls and event long-polling via Ktor + OkHttp.
- **Hardened Local Security**: Injects `STGUIAPIKEY` via process environment (never CLI args), auto-generates random GUI credentials on startup, and restricts cleartext traffic strictly to loopback.
- **Storage & Sync Rules**: Full POSIX filesystem sync (`MANAGE_EXTERNAL_STORAGE`), conflict/version (`.stversions`) managers, `.stignore` editor, QR pairing, and Wi-Fi / charging sync rules.
- **Broad Device Support**: `minSdk 21` (Android 5.0+) with core library desugaring, `targetSdk 35` (Android 15), and 16 KB ELF page-size alignment across `arm64-v8a`, `armeabi-v7a`, `x86_64`, and `x86`.

---

## Preview

![NeoSyncthing Settings Preview](docs/assets/screenshots/Settings.jpeg)

More device screenshots are available in the [Screenshots Gallery](docs/GALLERY.md).

---

## Building from Source

### Prerequisites

- **JDK 21** (full JDK with `javac`)
- **Go 1.23+**
- **Android SDK** (platform 35) & **Android NDK** (r26c+)

### Quick Start

```bash
# 1. Verify tools, configure SDK/licenses, and compile native Go binaries (4 ABIs)
make deps

# 2. Build Debug APK (outputs to builds/)
make apk

# 3. Install and launch on a connected device via ADB
make run
```

Other useful targets:

```bash
make apk-release   # Signed Release APK (R8 enabled) -> builds/
make bundle        # Android App Bundle (.aab) -> builds/
make test          # Run JVM unit tests
make lint          # Run Android Lint
```

> **Note on `minSdk 21`:** The Android/Compose dependency versions in [`android/gradle/libs.versions.toml`](android/gradle/libs.versions.toml) are intentionally pinned to preserve compatibility with Android 5.0+ devices and F-Droid builders.

---

## Documentation

Technical documentation lives in [`docs/`](docs/OVERVIEW.md) (covering architecture, native engine lifecycle, REST API, security, build/release, and i18n).

---

## Contributing

Contributions are welcome! See [`CONTRIBUTING.md`](CONTRIBUTING.md) for code style, architecture conventions, and pull request guidelines.

---

## License

NeoSyncthing is licensed under the **GNU General Public License v3.0 (GPL-3.0)** — see [`LICENSE`](LICENSE).

The embedded [Syncthing](https://syncthing.net/) Go core is licensed under the **Mozilla Public License 2.0 (MPL-2.0)**, which is compatible with GPL-3.0.

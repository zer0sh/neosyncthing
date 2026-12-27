---
title: NeoSyncthing — Private P2P File Sync for Android
description: Lightweight, native Syncthing client for Android built with Jetpack Compose and Material 3. Official Syncthing v2 Go core, zero cloud, Android 5.0–15.
hide:
  - navigation
  - toc
---

<div class="neo-hero" markdown>

![NeoSyncthing Banner](assets/screenshots/Banner.jpeg)

# Private, zero-cloud file sync for Android

<p class="neo-tagline">
Keep your photos, documents, and folders in sync directly between your phone, PC, and NAS — powered by the <strong>official Syncthing v2 Go core</strong> and wrapped in a fast <strong>Material 3</strong> interface.
</p>

<div class="neo-cta-row" markdown>
[:material-download: Download APK (Latest Release)](https://github.com/zer0sh/neosyncthing/releases/latest){ .md-button .md-button--primary }
[:material-image-multiple: View Screenshots](GALLERY.md){ .md-button }
[:material-github: Source Code](https://github.com/zer0sh/neosyncthing){ .md-button }
</div>

<p class="neo-micro">
Android 5.0 – 15 (API 21–35) &bull; Free &amp; Open Source (GPLv3) &bull; No account, no cloud, no tracking
</p>

</div>

<div class="neo-trust-bar">
  <div class="neo-trust-item">
    <strong>Official Syncthing v2 Core</strong>
    Unmodified Go engine running natively in a foreground service.
  </div>
  <div class="neo-trust-item">
    <strong>100% Local &amp; Peer-to-Peer</strong>
    Your files never touch third-party servers. Zero telemetry.
  </div>
  <div class="neo-trust-item">
    <strong>Hardened Local Security</strong>
    Loopback-only API with auto-generated GUI credentials &amp; TLS.
  </div>
  <div class="neo-trust-item">
    <strong>Universal Device Support</strong>
    64-bit &amp; 32-bit ABIs, 16 KB page-size ready for Android 15.
  </div>
</div>

## See it in action

<div class="neo-strip" markdown>
<div class="neo-shot" markdown>
![Dashboard](assets/screenshots/home.png)

Live speeds, global progress &amp; one-tap pause
</div>
<div class="neo-shot" markdown>
![Folders](assets/screenshots/folders.png)

Per-folder status, conflicts &amp; `.stversions` trash
</div>
<div class="neo-shot" markdown>
![Devices](assets/screenshots/devices.png)

Instant QR pairing &amp; live peer connections
</div>
<div class="neo-shot" markdown>
![Activity](assets/screenshots/activity.png)

Real-time transfer log with smart filters
</div>
</div>

## Built for everyday speed and control

<div class="grid cards" markdown>

-   :material-palette-outline:{ .lg .middle } **Material You & True AMOLED**

    ---

    Native Jetpack Compose UI with Dynamic Color, Light, Dark, and battery-saving pure black AMOLED themes.

-   :material-battery-charging-high:{ .lg .middle } **Smart Battery & Network Rules**

    ---

    Sync only on Wi-Fi/Ethernet and/or while charging, with selectable performance profiles.

-   :material-folder-lock:{ .lg .middle } **Full Storage & Conflict Control**

    ---

    Direct POSIX filesystem access, `.stignore` pattern editor, conflict resolver, and file version recovery.

-   :material-qrcode-scan:{ .lg .middle } **Effortless Device Pairing**

    ---

    Pair with your PC or NAS in seconds using QR codes, deep links, or local network discovery.

-   :material-shield-lock:{ .lg .middle } **Hardened by Design**

    ---

    API key passed via environment (never CLI args), auto-generated Web UI password, and `allowBackup="false"`.

-   :material-cellphone-link:{ .lg .middle } **Runs on Old & New Android**

    ---

    Supports Android 5.0 Lollipop (`minSdk 21`) up to Android 15 (`targetSdk 35`) across 4 ABIs.

</div>

## Why NeoSyncthing?

| Feature | NeoSyncthing | Legacy Android Clients | Cloud Sync (Drive / Dropbox) |
| :--- | :--- | :--- | :--- |
| **UI & Experience** | Native Jetpack Compose + Material 3 / AMOLED | Legacy XML / WebView wrappers | Proprietary, ad/upsell-heavy |
| **Sync Engine** | Maintained Syncthing v2 (16 KB Android 15 ready) | Unmaintained / outdated forks | Closed-source servers |
| **Privacy & Storage Limit** | Unlimited P2P, zero cloud, zero tracking | P2P, varies by fork | Storage caps & subscriptions |
| **Battery & Network Control** | Built-in Wi-Fi / charging rules & profiles | Basic or manual | Limited background control |
| **Android Support** | Android 5.0 (`API 21`) – Android 15 (`API 35`) | Often broken on Android 14+ | Drops older Android versions |

## How to install in 3 steps

1. **Download the APK** from [GitHub Releases](https://github.com/zer0sh/neosyncthing/releases/latest) (choose `fdroidRelease` or `playRelease` — both include all 4 ABIs).
2. **Allow installation** from your browser when Android prompts you.
3. **Grant storage & notification permissions**, then scan your PC's QR code to start syncing.

<div class="neo-cta-row" markdown>
[:material-download: Download NeoSyncthing APK](https://github.com/zer0sh/neosyncthing/releases/latest){ .md-button .md-button--primary }
[:material-book-open-variant: Developer Docs](OVERVIEW.md){ .md-button }
</div>

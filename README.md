<div align="center">

<img src="Banner.png" alt="Duskwave banner" width="100%" />

<br/>

# Duskwave

**Feel every note.**

A dark, cinematic music app for Android, Windows, Linux, and macOS — built and rebranded by **Jainam H Maru (Dev9269)**.

[![Download APK](https://img.shields.io/badge/Download-APK-ffb86b?style=for-the-badge&logo=android&logoColor=1a1008)](https://github.com/Dev9269/duskwave/releases/latest/download/Duskwave-v1.10.4.apk)
[![Website](https://img.shields.io/badge/Website-Live-8b7bff?style=for-the-badge&logo=googlechrome&logoColor=white)](https://dev9269.github.io/duskwave/)
[![Release](https://img.shields.io/badge/Release-v1.10.4-ff5d6c?style=for-the-badge&logo=github&logoColor=white)](https://github.com/Dev9269/duskwave/releases/latest)

<br/>

[Portfolio](https://dev9269.github.io/portfolio/) · [GitHub](https://github.com/Dev9269) · [X (Twitter)](https://x.com/Dev9269Git)

</div>

---

## Preview

<div align="center">
  <img src="docs/promo/promo-1.webp" alt="Duskwave promo 1" width="100%" />
  <br/><br/>
  <img src="docs/promo/promo-2.webp" alt="Duskwave promo 2" width="49%" />
  <img src="docs/promo/promo-3.webp" alt="Duskwave promo 3" width="49%" />
</div>

## About

**Duskwave** is an Android music streaming app with a bold, dark, cinematic interface. It is designed for people who want their music player to feel as good as the music itself — smooth, immersive, and made for late-night listening.

This repository contains the Duskwave Android project (phone app), a native Compose Desktop app for Windows/macOS/Linux, along with TV, Wear OS, shared, and backend modules.

> [!IMPORTANT]
> Duskwave is an independent project and is **not affiliated with, endorsed by, or connected to YouTube, Google, Spotify, or any other music service**. Use it at your own discretion and follow the terms of the services you access.

## Download

- **Website:** https://dev9269.github.io/duskwave/
- **Latest APK:** https://github.com/Dev9269/duskwave/releases/latest/download/Duskwave-v1.10.4.apk
- **Latest Windows installer:** https://github.com/Dev9269/duskwave/releases/latest/download/Duskwave-1.10.4-windows-x64-setup.exe
- **Latest Linux package:** https://github.com/Dev9269/duskwave/releases/latest/download/Duskwave-1.10.4-linux-amd64.deb
- **Latest macOS (Apple Silicon):** https://github.com/Dev9269/duskwave/releases/latest/download/Duskwave-1.10.4-macos-arm64.dmg
- **Latest macOS (Intel):** https://github.com/Dev9269/duskwave/releases/latest/download/Duskwave-1.10.4-macos-x64.dmg
- **All releases:** https://github.com/Dev9269/duskwave/releases

### Install (Android)

1. Download the APK from the website or releases page.
2. Open the downloaded file on your Android phone.
3. If Android asks, allow **Install unknown apps** for your browser/file manager (one-time).
4. Install and open **Duskwave**.

The APK is signed with the Duskwave release key. Builds signed with a different key cannot be
installed over it; uninstall the old app first (back up your data) when switching.

### Install (Windows)

1. Download `Duskwave-1.10.4-windows-x64-setup.exe` from the releases page.
2. Run the installer. Windows SmartScreen may ask you to confirm because the installer is not
   code-signed.
3. Launch **Duskwave** from the Start Menu or the desktop shortcut.

### Install (Linux)

1. Download `Duskwave-1.10.4-linux-amd64.deb`, `Duskwave-1.10.4-linux-x86_64.rpm`, or the
   `Duskwave-1.10.4-linux-x86_64.tar.gz` portable build.
2. Install the package:

```sh
sudo apt install ./Duskwave-1.10.4-linux-amd64.deb   # Debian / Ubuntu / Kali
sudo dnf install ./Duskwave-1.10.4-linux-x86_64.rpm  # Fedora / RHEL
```

The tarball needs no install: extract it and run `bin/Duskwave`. The app registers
`org.mpris.MediaPlayer2.duskwave`, so media keys and desktop widgets control playback.

### Install (macOS)

1. Download `Duskwave-1.10.4-macos-arm64.dmg` for Apple Silicon or `Duskwave-1.10.4-macos-x64.dmg`
   for Intel.
2. Open the DMG and drag **Duskwave** into **Applications**.
3. The build is not notarized, so the first launch needs **right-click → Open**, or:

```sh
xattr -dr com.apple.quarantine /Applications/Duskwave.app
```

Intel builds pin `onnxruntime` 1.20 because later releases dropped the Intel macOS native; this
keeps Automix working there.

## Highlights

- **Cinematic UI** — dark, modern player experience built for immersion.
- **Music playback** — stream and play music with queue/player controls.
- **YouTube Music sign-in** — account sign-in flow with Google account chooser.
- **Bluetooth & device playback** — works with Bluetooth audio devices.
- **Call-aware playback** — playback pauses during phone/voice calls and resumes after.
- **Playlists & library** — manage and browse your music.
- **Lyrics / player features** — rich now-playing experience.
- **Android TV module** — TV app module included in the project (`tv/`).
- **Wear OS module** — watch companion module included (`wearos/`).
- **Listen Together backend** — backend module for shared listening features (`backend/`).

## Project Structure

```text
.
├── app/          # Main Android phone app
├── desktopApp/   # Compose Desktop app (Windows/macOS/Linux)
├── desktopUi/    # Desktop player UI shared with the phone's player
├── tv/           # Android TV app
├── wearos/       # Wear OS companion app
├── shared/       # Shared Kotlin logic
├── sharedUi/     # Shared UI components
├── backend/      # Listen Together backend
├── web/          # Web-related assets
├── website/      # Cinematic landing/download website
├── docs/         # GitHub Pages site + project docs
├── native/       # Native components
├── tools/        # Project tools/scripts
└── gradle/       # Gradle wrapper/config
```

## Tech Stack

- **Language:** Kotlin
- **Build:** Gradle (Kotlin DSL)
- **Platform:** Android (phone), Android TV, Wear OS
- **Min SDK:** 26
- **Target SDK:** 36
- **JDK:** 17

## Build Locally

### Prerequisites

- Android Studio (latest stable recommended) or Android SDK command-line tools
- **JDK 17**
- Android SDK + platform tools

### Clone

```bash
git clone https://github.com/Dev9269/duskwave.git
cd duskwave
```

### Build Debug APK (Windows)

```powershell
$env:JAVA_HOME="C:\Program Files\Eclipse Adoptium\jdk-17.0.17.10-hotspot"
$env:ANDROID_HOME="$env:LOCALAPPDATA\Android\Sdk"
$env:Path="$env:JAVA_HOME\bin;$env:ANDROID_HOME\platform-tools;$env:Path"

.\gradlew.bat :app:assembleProdDebug
```

APK output:

```text
app/build/outputs/apk/prod/debug/app-prod-universal-debug.apk
```

### Install to a connected device

```powershell
adb install -r app\build\outputs\apk\prod\debug\app-prod-universal-debug.apk
```

### Build Desktop (Windows)

The desktop app is built from the same Kotlin codebase as the phone app — no Electron or
web player. It needs **JDK 21**, plus:

- **CMake 3.22+**, **Ninja**, and a **MinGW-w64** C++ compiler for the native window, SMTC,
  and Automix analyser bridges.
- **WiX 3** for the `.exe`/`.msi` installers.

```powershell
$env:JAVA_HOME="C:\Path\To\jdk-21"
$env:Path="$env:JAVA_HOME\bin;<mingw64>\bin;<cmake>\bin;$env:Path"

# Run from source
.\gradlew.bat :desktopApp:run

# Portable app image
.\gradlew.bat :desktopApp:createDistributable

# Windows installer
.\gradlew.bat :desktopApp:packageExe
```

Outputs:

```text
desktopApp/build/compose/binaries/main/app/Duskwave/Duskwave.exe
desktopApp/build/compose/binaries/main/exe/Duskwave-<version>.exe
```

On macOS, `:desktopApp:packageDmg` produces the `.dmg`; Linux builds use `packageDeb` /
`packageRpm`. jpackage only packages its own host platform, so use the matching system or CI.

### Desktop CI

[`.github/workflows/desktop-compose.yml`](.github/workflows/desktop-compose.yml) builds the Compose
app on every desktop change:

- **Linux x64** (Ubuntu 24.04): tests, `.deb`, `.rpm`, and a portable `.tar.gz`.
- **macOS Intel** (`macos-15-intel`) and **macOS Apple Silicon** (`macos-15`): tests and a `.dmg`.

Both macOS jobs are green as of v1.10.4, and the Linux `.deb` was installed and launched on
Kali 2026.3 with playback, Settings, and MPRIS verified.

## Website

The cinematic landing/download page lives in [`docs/`](./docs) (GitHub Pages) and is published at:

https://dev9269.github.io/duskwave/

## Security & Privacy Notes

- This is an actively developed project. Review permissions before installing.
- For production/release distribution, use a proper release keystore and non-debug build configuration.
- Do not commit secrets/keystores (`local.properties`, keystore files, tokens).

## Credits

- **Jainam H Maru (Dev9269)** — Developer & creator  
  [Portfolio](https://dev9269.github.io/portfolio/) · [GitHub](https://github.com/Dev9269) · [X](https://x.com/Dev9269Git)

- Based on the original open-source upstream project and community contributions (GPLv3).

## Disclaimer

Duskwave is provided for educational/personal use. You are responsible for how you use the app and for complying with applicable laws and third-party service terms.

## License

This project is licensed under the **GNU General Public License v3.0 (GPL-3.0)**.  
See [LICENSE](./LICENSE) for details.

<div align="center">

<img src="Banner.png" alt="Duskwave - feel every note" width="100%" />

# Duskwave

### A cinematic music player for Android, Windows, Linux, and macOS.

Dark, loud, and built for after dark. One Kotlin codebase, four native platforms - no Electron, no web wrapper.

[![Download APK](https://img.shields.io/badge/Download-APK-ffb86b?style=for-the-badge&logo=android&logoColor=1a1008)](https://github.com/Dev9269/duskwave/releases/latest/download/Duskwave-v1.10.4.apk)
[![Download for Windows](https://img.shields.io/badge/Download-Windows-8b7bff?style=for-the-badge&logo=windows&logoColor=white)](https://github.com/Dev9269/duskwave/releases/latest/download/Duskwave-1.10.4-windows-x64-setup.exe)
[![Website](https://img.shields.io/badge/Website-Live-ff5d6c?style=for-the-badge&logo=googlechrome&logoColor=white)](https://dev9269.github.io/duskwave/)
[![Star on GitHub](https://img.shields.io/badge/Star-on%20GitHub-ffd166?style=for-the-badge&logo=github&logoColor=1a1008)](https://github.com/Dev9269/duskwave)

[![Release](https://img.shields.io/github/v/release/Dev9269/duskwave?style=flat-square&color=ffb86b&label=release)](https://github.com/Dev9269/duskwave/releases/latest)
[![License](https://img.shields.io/github/license/Dev9269/duskwave?style=flat-square&color=8b7bff)](./LICENSE)
[![Desktop CI](https://img.shields.io/github/actions/workflow/status/Dev9269/duskwave/desktop-compose.yml?style=flat-square&label=desktop%20CI)](https://github.com/Dev9269/duskwave/actions/workflows/desktop-compose.yml)
[![Stars](https://img.shields.io/github/stars/Dev9269/duskwave?style=flat-square&color=ffd166)](https://github.com/Dev9269/duskwave/stargazers)

[**Download**](#download) &nbsp;&middot;&nbsp; [**Watch demo**](https://github.com/Dev9269/duskwave/releases/download/v1.10.4/Duskwave-demo.mp4) &nbsp;&middot;&nbsp; [**Website**](https://dev9269.github.io/duskwave/) &nbsp;&middot;&nbsp; [**Releases**](https://github.com/Dev9269/duskwave/releases) &nbsp;&middot;&nbsp; [**Discussions**](https://github.com/Dev9269/duskwave/discussions) &nbsp;&middot;&nbsp; [**Report a bug**](https://github.com/Dev9269/duskwave/issues)

</div>

---

> [!TIP]
> **If Duskwave earns a spot in your playlist, star the repo.** Stars are the single biggest way to help more people discover it.

## Why Duskwave

- **Four platforms, one codebase.** A native Compose app for Android, Windows, Linux, and macOS - not a browser in a frame.
- **Listen Together.** Start a room, share a six-character code, and everyone hears the same track at the same second.
- **Laptop volume boost.** Up to +12 dB through a final-stage peak limiter, so quiet laptop speakers get louder without turning into clipping mush.
- **Call-aware Bluetooth playback.** Android pauses when a call arrives and resumes when it ends.
- **Automix.** An on-device ONNX beat model drives beat-aware transitions, even offline.
- **Lyrics and a living player.** Synced lyrics, a cinematic now-playing screen, and a player that reacts to the artwork.
- **Free and open source.** No ads, no subscriptions, no account required to listen. GPL-3.0.

## Preview

<div align="center">
  <img src="docs/promo/promo-1.webp" alt="Duskwave now playing" width="100%" />
  <br/><br/>
  <img src="docs/promo/promo-2.webp" alt="Duskwave library" width="49%" />
  <img src="docs/promo/promo-3.webp" alt="Duskwave player" width="49%" />
</div>

### Real app screenshots (desktop)

<div align="center">
  <img src="docs/screens/desktop-home.png" alt="Duskwave desktop app screenshot - home" width="100%" />
  <br/><br/>
  <img src="docs/screens/desktop-player.png" alt="Duskwave desktop app screenshot - player" width="100%" />
</div>

## Download

| Platform | Package | Notes |
| --- | --- | --- |
| **Android** | [Duskwave APK](https://github.com/Dev9269/duskwave/releases/latest/download/Duskwave-v1.10.4.apk) | Android 8.0+ |
| **Windows** | [Duskwave installer](https://github.com/Dev9269/duskwave/releases/latest/download/Duskwave-1.10.4-windows-x64-setup.exe) | Windows 10/11 x64 |
| **Linux** | [.deb](https://github.com/Dev9269/duskwave/releases/latest/download/Duskwave-1.10.4-linux-amd64.deb) &middot; [.rpm](https://github.com/Dev9269/duskwave/releases/latest/download/Duskwave-1.10.4-linux-x86_64.rpm) &middot; [portable .tar.gz](https://github.com/Dev9269/duskwave/releases/latest/download/Duskwave-1.10.4-linux-x86_64.tar.gz) | Debian/Ubuntu/Kali, Fedora/RHEL, or any x64 distro |
| **macOS** | [Apple Silicon DMG](https://github.com/Dev9269/duskwave/releases/latest/download/Duskwave-1.10.4-macos-arm64.dmg) &middot; [Intel DMG](https://github.com/Dev9269/duskwave/releases/latest/download/Duskwave-1.10.4-macos-x64.dmg) | M-series or Intel |

All builds live on the [releases page](https://github.com/Dev9269/duskwave/releases).

<details>
<summary><b>Install on Android</b></summary>

1. Download the APK from the website or releases page.
2. Open it on your phone.
3. If Android asks, allow **Install unknown apps** for your browser or file manager (one-time).
4. Install and open **Duskwave**.

The APK is signed with the Duskwave release key. A build signed with a different key cannot be installed over it; uninstall the old app first and back up your data.

</details>

<details>
<summary><b>Install on Windows</b></summary>

1. Download `Duskwave-1.10.4-windows-x64-setup.exe`.
2. Run it. SmartScreen may ask you to confirm because the installer is not code-signed.
3. Launch **Duskwave** from the Start Menu or the desktop shortcut.

</details>

<details>
<summary><b>Install on Linux</b></summary>

```sh
sudo apt install ./Duskwave-1.10.4-linux-amd64.deb   # Debian / Ubuntu / Kali
sudo dnf install ./Duskwave-1.10.4-linux-x86_64.rpm  # Fedora / RHEL
```

The portable tarball needs no install: extract it and run `bin/Duskwave`. The app registers `org.mpris.MediaPlayer2.duskwave`, so media keys and desktop widgets control playback.

</details>

<details>
<summary><b>Install on macOS</b></summary>

1. Open the DMG and drag **Duskwave** into **Applications**.
2. The build is not notarized, so the first launch needs **right-click &rarr; Open**, or:

```sh
xattr -dr com.apple.quarantine /Applications/Duskwave.app
```

</details>

## Under the hood

- **Kotlin + Compose Multiplatform** for Android and desktop, with a shared player UI.
- **Media3/ExoPlayer** on Android, including FFmpeg decoding and a native audio path.
- **Ktor** networking, **kotlinx.serialization**, and **ONNX Runtime** for Automix.
- **Native bridges** for Windows SMTC, the Linux MPRIS/desktop integration, and the Automix analyser.
- **Robot-tested artifacts** - Linux and both macOS architectures build, test, and package in CI on every desktop change.

## Architecture

```mermaid
flowchart TB
  subgraph Clients
    A[Android app\napp/]
    D[Desktop app\ndesktopApp/]
    W[Wear OS\nwearos/]
    T[TV\ntv/]
    WEB[Web / website\nweb/ website/]
  end

  subgraph Shared
    SU[Shared UI\nsharedUi/]
    S[Shared core\nshared/]
    DU[Desktop UI\ndesktopUi/]
    N[Native bridges\nnative/]
  end

  subgraph Services
    B[Backend\nbackend/]
    LT[Listen Together server]
  end

  A --> SU
  D --> DU
  DU --> SU
  A --> S
  D --> S
  W --> S
  T --> S
  SU --> S
  D --> N
  A -->|playback / media| M[Media3 / ExoPlayer\n+ audio pipeline]
  S -->|networking / metadata| K[Ktor + APIs]
  S -->|Automix| O[ONNX Runtime]
  S -->|Listen Together| LT
  B --> LT
```

| Module | Purpose |
| --- | --- |
| `app/` | Android application (Media3 playback, services, Android UI entry). |
| `shared/` | Shared business logic, data, playback/domain models, networking. |
| `sharedUi/` | Shared Compose Multiplatform UI used across platforms. |
| `desktopApp/` | Desktop app entry/packaging (Windows/Linux/macOS). |
| `desktopUi/` | Desktop-specific UI integration. |
| `native/` | Native integrations (desktop/platform bridges, analyser/native components). |
| `backend/` | Backend/service components (including Listen Together support). |
| `web/` / `website/` | Web assets and project website. |
| `wearos/` / `tv/` | Wear OS and TV clients. |

## Roadmap

- Flatpak, Homebrew cask, and Scoop manifests for one-command installs.
- More themes, visualizers, and player layouts.
- Better Linux tray support across GNOME/KDE.
- More lyrics providers and translation coverage.

Have an idea? Open a [discussion](https://github.com/Dev9269/duskwave/discussions) or an [issue](https://github.com/Dev9269/duskwave/issues). For a list of entry points, see the [good first issues](https://github.com/Dev9269/duskwave/issues?q=is%3Aissue+is%3Aopen+label%3A%22good+first+issue%22).

## Contributing

Contributions are welcome - code, translations, bug reports, or a better screenshot.

1. Fork the repo and create a branch.
2. Keep changes focused and match the surrounding style.
3. Run the relevant checks before opening a PR (`./gradlew :shared:jvmTest :desktopApp:test` for desktop work).
4. Describe what changed and why.

If you are unsure where to start, ask in [Discussions](https://github.com/Dev9269/duskwave/discussions).

<details>
<summary><b>Build from source</b></summary>

### Prerequisites

- **JDK 17** for the Android app, **JDK 21** for desktop.
- Android SDK + platform tools.
- For desktop: **CMake 3.22+**, **Ninja**, **MinGW-w64**, and **WiX 3** on Windows.

### Android

```powershell
# Point JAVA_HOME at your JDK 17 install first.
$env:ANDROID_HOME="$env:LOCALAPPDATA\Android\Sdk"

.\gradlew.bat :app:assembleProdDebug
adb install -r app\build\outputs\apk\prod\debug\app-prod-universal-debug.apk
```

### Desktop

```powershell
.\gradlew.bat :desktopApp:run             # run from source
.\gradlew.bat :desktopApp:createDistributable
.\gradlew.bat :desktopApp:packageExe     # Windows installer
```

On macOS use `:desktopApp:packageDmg`; on Linux use `:desktopApp:packageDeb` or `:desktopApp:packageRpm`. jpackage only packages its own host platform, so build each target on that OS or in CI.

Desktop CI: [`.github/workflows/desktop-compose.yml`](.github/workflows/desktop-compose.yml) runs Linux and both macOS architectures on every desktop change.

</details>

## FAQ

**Is Duskwave free?**
Yes. It is open source under GPL-3.0, with no ads or subscriptions.

**Why does Windows warn when I install?**
The installer is not code-signed yet, so SmartScreen asks for confirmation. Click **More info &rarr; Run anyway**.

**Why does macOS say the app is damaged?**
It is not notarized. Right-click the app and choose **Open**, or run the `xattr` command above.

**Is Duskwave affiliated with YouTube, Google, or Spotify?**
No. It is an independent project. You are responsible for complying with the terms of the services you access.

## Credits

**Jainam H Maru (Dev9269)** - developer and creator
[Portfolio](https://dev9269.github.io/portfolio/) &middot; [GitHub](https://github.com/Dev9269) &middot; [X](https://x.com/Dev9269Git)

Built with Kotlin, Compose Multiplatform, Media3, Ktor, ONNX Runtime, InnerTubeX, and NewPipeExtractor.

## Privacy

See the [Duskwave Privacy Policy](https://dev9269.github.io/duskwave/privacy.html). Listening stats stay on your device unless you turn on the opt-in listening profile sync or Google Drive backup.

## License

GNU General Public License v3.0. See [LICENSE](./LICENSE).

<div align="center">
  <br/>
  <sub>If Duskwave made your night a little louder, <a href="https://github.com/Dev9269/duskwave">star the repo</a>.</sub>
</div>

# Duskwave iOS (Phase 0) — Sideload Guide (Windows, no Mac)

This build is an **unsigned `.ipa`** produced by GitHub Actions. You can install it on a real iPhone from Windows using a free Apple ID.

## What you get
- Unsigned IPA artifact: `Duskwave-ios-unsigned-ipa` (from GitHub Actions workflow **iOS (Unsigned IPA)**)
- Current Phase 0 app: walking skeleton ("Duskwave iOS build is alive") + background-audio capability declared.
- Not yet: full local library import/playback parity (next phases).

## Option A — Sideloadly (recommended on Windows)
1. Install iTunes + iCloud (non-Microsoft Store versions recommended by Sideloadly) if needed, or the Apple device drivers Sideloadly asks for.
2. Download and install [Sideloadly](https://sideloadly.io/).
3. On GitHub: open the repo Actions run for **iOS (Unsigned IPA)** → download `Duskwave-ios-unsigned-ipa` → unzip to get `Duskwave-unsigned.ipa`.
4. Connect your iPhone by USB. Trust the computer on the phone.
5. Open Sideloadly, select your device, drag in `Duskwave-unsigned.ipa`.
6. Enter your Apple ID when prompted (used only for local signing/provisioning by Apple).
7. Click Start. Wait for install to complete.

## Option B — AltStore (Windows + Wi-Fi)
1. Install AltStore on Windows from [altstore.io](https://altstore.io/).
2. Install AltServer/AltStore to your iPhone (follow AltStore docs; needs iTunes/iCloud drivers).
3. Download/unzip the IPA artifact.
4. In AltStore on iPhone, install the IPA (you may need to share/open the IPA in AltStore).

## iOS settings required
- **Developer Mode** (iOS 16+): Settings → Privacy & Security → Developer Mode → ON (reboot required).
- **Trust developer**: Settings → General → VPN & Device Management (or Profiles & Device Management) → trust your Apple ID developer app.

## Free Apple ID limits (important)
- Apps must be **re-signed every 7 days** (they expire otherwise).
- Maximum **3 sideloaded apps** active with a free Apple ID.
- Same Apple ID can be reused in Sideloadly/AltStore to refresh before expiry.
- Push notifications / some entitlements may not work with free provisioning (not needed for Phase 0).

## Common issues
- **"App could not be installed" / integrity**: re-run Sideloadly, ensure Developer Mode is on, trust the profile.
- **Expired after 7 days**: reconnect and reinstall/refresh with Sideloadly or AltStore.
- **No device detected**: use a data USB cable, unlock phone, trust computer, reinstall Apple Mobile Device drivers.
- **Apple ID verification**: use an app-specific password if your account requires it.
- **Unsigned IPA won't install directly**: normal. Unsigned IPAs must be signed by Sideloadly/AltStore with your Apple ID before install.

## iOS Simulator (no Mac needed to watch it run)
The **Simulator smoke test (live run)** CI job boots an iPhone simulator on a
macOS runner, installs the app, adds three generated WAV tracks to its
Documents folder and drives these states:
- empty library
- populated Library
- Now Playing while audio is playing
- Search tab

It uploads the **`Duskwave-ios-simulator`** artifact containing:
- `01-home-empty.png`, `02-home.png`, `03-explore.png`, `04-radio.png`,
  `05-library.png`, `06-search-browse.png`, `07-search-query.png`,
  `08-now-playing.png`
- `now-playing.mp4` (short screen recording)
- `Duskwave-simulator-arm64.zip` (simulator `.app`, arm64 only)

The iOS Simulator itself only runs on macOS with Xcode, so it cannot run on a
Windows PC. If you have an Apple Silicon Mac, unzip the simulator app and run:
```bash
xcrun simctl boot "iPhone 16"
open -a Simulator
xcrun simctl install booted /path/to/Duskwave.app
xcrun simctl launch booted com.jainam.duskwave
```
`DUSKWAVE_TAB=0..4` (0 Home, 1 Explore, 2 Radio, 3 Library, 4 Search),
`DUSKWAVE_QUERY=...` and `DUSKWAVE_AUTOPLAY=1` can be passed via
`SIMCTL_CHILD_...` environment variables for scripted states.

## For developers
- CI workflow: `.github/workflows/ios.yml`
- Xcode wrapper: `iosApp/` (generated with XcodeGen in CI)
- Kotlin framework module: `iosAppCore/` (Compose Multiplatform, static framework `ComposeApp`)
- The IPA is unsigned on purpose (`CODE_SIGNING_ALLOWED=NO`); sideloading tools apply signing.

# Phase 0 — iOS walking skeleton (status)

## Goal
Produce a downloadable unsigned iOS IPA from GitHub Actions (macOS runner) that installs via Sideloadly/AltStore on a real iPhone. No Mac required for the developer.

## Agent roster (discovered locally)
- `kilo` / `kilocode` (CLI, v7.10.0)
- `gemini` (CLI, v0.74.1)
- `qwen` (CLI, v0.30.6)
- `amp` (CLI, v0.0.1797681644)
- `agy` (Antigravity CLI, v1.6.1)
- `freebuff` (CLI, v0.2.39)
- `opencode` (this session, head/orchestrator)
- `ollama` — present but excluded by user instruction

## Work split (Phase 0)
| Task | Owner | Status | Notes |
|---|---|---|---|
| Create integration branch `feat/ios` worktree | opencode (head) | done | `C:\Users\jainam\Duskwave-wt\ios` |
| Add `iosArm64`/`iosSimulatorArm64` to `shared` | opencode (head) | done | commonMain-only for iOS; JVM code remains in jvmSharedMain |
| Add `iosAppCore` Compose Multiplatform module (static `ComposeApp.framework`) | opencode (head) | done | Minimal "Duskwave iOS walking skeleton" Compose screen |
| Add `iosApp/` Xcode wrapper + XcodeGen project | opencode (head) | done | `project.yml`, Swift entry, assets, Info.plist via XcodeGen |
| Add GitHub Actions workflow `ios.yml` (unsigned IPA artifact) | opencode (head) | done | macos-15, xcodegen, `linkReleaseFrameworkIosArm64`, `xcodebuild CODE_SIGNING_ALLOWED=NO` |
| Sideload documentation (Windows) | opencode (head) | done | `docs/ios/SIDELOAD.md` |
| Review/risks handoff | gemini/qwen/amp/agy/freebuff (CLI) | pending | Run non-interactive reviews; capture to `.agents/handoffs/` |
| CI green on GitHub | opencode (head) | pending | Requires push + Actions run |
| Real-device install verification | user | pending | Needs iPhone + Sideloadly/AltStore + free Apple ID |

## Phase 1 (next) — make `shared` truly multiplatform
- Move portable code from `shared/src/jvmSharedMain` into `commonMain` where possible.
- Add Ktor Darwin engine + expect/actuals for file/time/base64/hash/logging.
- Isolate InnerTubeX/NewPipe/Jsoup/ONNX behind interfaces; stub on iOS.
- Gate: `:shared:jvmTest` + desktop tests + Android assemble green, and `:shared` links for iOS.

## Phase 2 (next) — port `sharedUi` to common/ios
- Move `sharedUi` UI from `jvmSharedMain` to `commonMain`.
- Add `iosMain` actuals for expect hooks (status bars/insets, haptics, artwork palette, backdrop blur, context click, player platform utils).
- Verify Coil3/Haze/lifecycle on iOS.

## Phase 3 (next) — real iOS app
- `iosAppCore` controller + IosPlayerHost/IosAppUiHost.
- AVPlayer engine, background audio, MPNowPlayingInfoCenter, MPRemoteCommandCenter.
- Local file import (UIDocumentPicker) + metadata (AVAsset) + JSON library index.
- Wire shared player screens to local library.

## Definition of done (per phase)
- No unrelated dirty files touched (`PlaybackService.kt`, `ArtworkBitmapLoader.kt`, `docs/demo-poster.jpg` remain uncommitted).
- Existing JVM/Android/desktop builds remain green.
- iOS workflow green on macOS runner.
- Handoff note written.

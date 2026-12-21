# Phase 0 handoff (head: opencode)

## What landed
- `feat/ios` branch worktree created at `C:\Users\jainam\Duskwave-wt\ios` (base `ca6038a`).
- `shared/build.gradle.kts`: added `iosArm64()` + `iosSimulatorArm64()` targets and minimal `iosMain` deps (coroutines/serialization). JVM source sets unchanged.
- `settings.gradle.kts`: includes `:iosAppCore` when on macOS or `-PenableIos=true` (keeps Windows/Android/desktop loops unaffected).
- `iosAppCore/`: new KMP module producing static `ComposeApp.framework` (iosArm64 + iosSimulatorArm64) with a Compose `MainViewController()` walking-skeleton UI.
- `iosApp/`: XcodeGen `project.yml` + SwiftUI wrapper (`DuskwaveIosApp` / `ContentView`) importing `ComposeApp`; assets/Info.plist configured (background audio mode, display name, bundle id `com.jainam.duskwave`).
- `.github/workflows/ios.yml`: macos-15 workflow builds `:iosAppCore:linkReleaseFrameworkIosArm64 -PenableIos=true`, generates Xcode project via XcodeGen, runs `xcodebuild ... CODE_SIGNING_ALLOWED=NO`, packages unsigned `Payload/*.app` into `Duskwave-unsigned.ipa`, uploads artifact.
- `docs/ios/SIDELOAD.md`: Windows sideload instructions (Sideloadly/AltStore, 7-day resign, 3-app limit, Developer Mode).
- `.agents/tasks/phase0.md`: task board + phase plan.

## Local verification (Windows)
- `.\gradlew.bat :shared:jvmTest --console=plain` => BUILD SUCCESSFUL (1m 32s). No Android SDK required.
- `git status` shows only intended iOS files.

## Agent dispatch (per user request)
Discovered/available CLIs: kilo/kilocode 7.10.0, gemini 0.74.1, qwen 0.30.6, amp 0.0.1797681644-gfa46c7, agy 1.6.1, freebuff 0.2.39, opencode 7.10.0. Ollama excluded by request.
Attempted non-interactive review runs with qwen/gemini; both require interactive auth/config in this environment (qwen: no auth type selected; gemini: browser auth prompt). Their outputs were discarded. Remaining agents can be used for Phase 1 once authenticated/non-interactive flags are confirmed.

## Known risks / next fixes
- `sharedUi` has no iOS targets yet (all UI is in jvmSharedMain). Phase 2 must move UI to commonMain + add iosMain actuals for expect hooks.
- Kotlin/Native iOS toolchain download will occur on first macOS CI run (expected).
- `xcodegen` + framework search paths must match CI-built framework location; confirm on first Actions run.
- Unsigned IPA requires sideload signing (Sideloadly/AltStore) and free Apple ID re-sign every 7 days.
- JVM-only `shared` APIs (InnerTubeX/NewPipe/Jsoup/ONNX/java.*) remain in jvmSharedMain; iOS MVP must not depend on them until Phase 1 ports/stubs land.

## Next (Phase 1)
1. Port portable `shared/src/jvmSharedMain` code to `commonMain` (start with settings/models/canvas/lyrics parsing pieces that are pure Kotlin).
2. Add `ktor-client-darwin` in iosMain; abstract HTTP engine.
3. Replace `java.*` usages (Locale/UUID/Base64/MessageDigest/ConcurrentHashMap/File/TimeUnit) with KMP equivalents or expect/actual.
4. Gate JVM-only YouTube/ONNX/SMBJ behind interfaces; provide iOS "not available" implementations.
5. Keep `:shared:jvmTest` and desktop tests green after each move.

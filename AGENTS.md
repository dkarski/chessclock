# ChessClock: rules for coding agents

These rules come from kompakt-app-template and are the same in every app made from it; app-specific decisions live in
README.md, CONTRIBUTING.md and docs/. Codex reads this file directly, Claude Code through CLAUDE.md. If
AGENTS.local.md exists (local notes outside Git), read it as well.

Before adding UI, [choose a screen](docs/ARCHITECTURE.md#choose-a-screen). Reuse the shell and debug previews.
Use product-specific layouts where the task needs them. Document significant departures in the
project decisions. Keep the MMD divider workaround inside `AppHeader`.

Target device: **Mudita Kompakt** (MuditaOS K, AOSP 12 / API 31, MediaTek MT6761, 3 GB RAM,
E Ink 4.3" 800×480, no Google services). Real-device behaviour beats emulator behaviour.

## Stack (do not change without a recorded reason in the project's decisions)
- Kotlin + Jetpack Compose, one `ComponentActivity`, UI wrapped in `ThemeMMD`.
- Follow [Ink Shared](CONTRIBUTING.md#ink-shared) for Gradle setup, component ownership and upgrades.
  Prefer Ink UI for dotted separators and primary actions. Never hand-edit installed Ink Tools files.
- Design System: **MMD v1** (`com.mudita:MMD`, https://github.com/mudita/MMD). For other controls use `*MMD` components first
  (`TextMMD`, `ButtonMMD`, `OutlinedButtonMMD`, `SwitchMMD`, `CheckboxMMD`, `TopAppBarMMD`, `LazyColumnMMD`,
  `HorizontalDividerMMD`, ...). Fall back to plain Material 3 only when MMD has no equivalent; `ThemeMMD` styles it.
- Navigation: `enum class Screen` + `rememberSaveable` + `BackHandler` in `ui/App.kt`. No navigation library.
- No new dependencies without a written justification. Forbidden: AppCompat, Google Play Services, Firebase,
  WebView, React Native/JS runtimes, analytics SDKs.
- No `INTERNET` permission unless a feature really needs it. No new permissions without a recorded reason.

## E Ink rules
- Black and white only: no grey, also not for disabled states (draw them dotted).
  No gradients, no shadows (borders/dividers instead). A dark theme swaps black and white (`DarkColors` in
  `ui/theme/AppTheme.kt`).
- No animations, transitions, ripples, spinners or auto-refreshing content. Loading states are static.
- Prefer paging/jump scrolling over smooth scrolling; avoid state changes that redraw the whole screen.
- Do not intercept long-press Home (system screen refresh) or the control button (task manager).
- Launcher icon: `mipmap-anydpi/ic_launcher.xml` has two layers that must not share a file. `<foreground>` is the icon
  as shown on the phone. `<monochrome>` (`drawable/ic_launcher_monochrome.xml`) is used by themed icons (Android 13+),
  which take only its alpha: it must be the mark alone, without a filled frame, or the icon turns into one solid shape.
  When the launcher mark changes, change the monochrome file with it and run `python3 scripts/launcher_icon.py check`
  (also in CI). The store icon is a separate file with no frame at all (`store/`, `scripts/store_icon.py`).

## Code style
- Prefer stateless screens with state down and events up. Keep transient UI state local and include a `@Preview`.
- Strings in `res/values/strings.xml` (EN) and every translation folder the app ships. Run
  `python3 scripts/i18n_check.py --quiet`. Only debug preview examples may use sample labels.
- Keep work off the main thread; no blocking I/O in composables.

## Testing a change

Start with [the behavior catalog](ACCEPTANCE.md) and [Testing](docs/TESTING.md).
Use the smallest reliable check for the changed behavior. Update the declaration,
native tests and generated catalog together. Reference the ID in acceptance criteria.
Close work only when criteria pass and significant risks are ruled out. Record
evidence and remaining gaps. If a serious gap remains, state the next targeted check.
Full product regression is for release preparation or an explicit owner request only.
A CI build or a successful subset does not establish release readiness.

## Device readiness

Before authorized device work, read [docs/DEVICE.md](docs/DEVICE.md) and use `scripts/kompakt_device.py`.
Do not implement another wake/unlock fallback. The helper handles Android keyguard and Mudita NotificationShade,
selects one device, verifies the active window and captures screenshot evidence. Inspect the image or confirm a touch.
Never change security settings or screen timeouts to make tests pass. Explicit restrictions on physical-device use
still apply; an authorized install/review includes normal wake and dismissal. A real credential prompt needs the user.

## Commands (run from the repo root)
- `scripts/run.sh`: build debug, install on the connected device, launch.
- `scripts/shot.sh [name]`: screenshot to `screenshots/`. When device use is authorized, review it after UI changes.
- `scripts/device-info.sh`: device facts (API, screen, density).
- Releases: follow [Releasing](docs/RELEASING.md). Only CI signs. Publish the exact draft after signed acceptance within the authorized scope.
  Signing keys and credentials never belong in Git. Pull request titles follow CONTRIBUTING.md.
- `scripts/bench.sh [pkg] [activity] [runs]`: cold start, PSS, APK size.
- `./gradlew :app:assembleDebug`: compile check without a device (source `scripts/env.sh` first).
- `python3 scripts/licenses.py`: regenerate runtime licence notices after a dependency change.
- `python3 scripts/uitest.py smoke`: device check of the shared screens on the `.test` app
  (build with `assembleDebug -PtestInstall`, then install the APK using `adb -s SERIAL install -r`). Never test on `.debug`, it may hold real data.

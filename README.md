# ChessClock

A chess clock for two players on one board, with standard time, increment and delay controls.
Made for the [Mudita Kompakt](https://mudita.com/products/phones/mudita-kompakt/) and its E Ink screen.

<p>
  <img src="store/screenshots/01-clock.png" width="190" alt="Both clocks at 5:00 before a game">
  <img src="store/screenshots/02-paused.png" width="190" alt="A paused game with move counters and the pause bar">
  <img src="store/screenshots/03-times.png" width="190" alt="The time control list with own times and presets">
  <img src="store/screenshots/05-tones.png" width="190" alt="The choice of move and time-out tones">
</p>

## Features

- Each player sees their own time, and the running side is clearly marked.
- Standard, Fischer, Bronstein and Simple Delay, with multi-stage and unequal time controls.
- Your own list of times, a move counter and undo, a low-time warning, sounds and vibration.
- A paused game survives a restart.
- 63 languages. Fully offline. No account, ads, tracking or permissions.

## Install

There is no release yet.

## Support and contact

ChessClock is free. If you enjoy it, you can leave a tip:

[![Support me on Ko-fi](https://ko-fi.com/img/githubbutton_sm.svg)](https://ko-fi.com/danielkarski)

For bugs and ideas, open an [issue](https://github.com/dkarski/chessclock/issues) or email
daniel.karski5q@gmail.com.

## Privacy and license

ChessClock collects no data. See the [Privacy Policy](docs/PRIVACY_POLICY.md) and [Terms of Use](docs/TERMS_OF_USE.md).

Copyright 2026 Daniel Karski. Licensed under the [Apache License 2.0](LICENSE).

To build the app or contribute, see the sections below and [CONTRIBUTING.md](CONTRIBUTING.md).

## Requirements (macOS)
- Android Studio (its bundled JBR is used as the JDK) and the Android SDK in `~/Library/Android/sdk`
  (platform 35, build-tools 35, platform-tools).
- Mudita Kompakt with USB debugging enabled in the developer options.

The scripts set `JAVA_HOME` and `PATH` themselves (`scripts/env.sh`), so the shell profile does not need changes.

## Ink Shared

Ink UI supplies the dotted separator and primary action to keep their MMD styling and
accessibility consistent. Import `dev.dkarski.ink.ui.DottedDivider` and
`dev.dkarski.ink.ui.AppButton` inside AppTheme. Pass localized text, onClick and enabled
from the screen. A custom modifier replaces the default full width. Keep outlined and
header actions, theme, resources, state and navigation in the app.

Gradle downloads the pinned version from the public [Ink Shared](https://github.com/dkarski/ink-shared)
repository; no extra setup is needed. To test a local build of the library, pass `-PinkUiRepo=<directory>`, or for
source development `--include-build <ink-shared>/ui` (this overrides the pin; verify releases without it). Change
inkUi in `gradle/libs.versions.toml` together with affected calls and regenerated [notices](docs/licenses/README.md).

Ink Tools runs directly from this checkout with Python 3.9+. Edit screenshot recipes in
`scripts/store_shots_config.py` and app operations in `scripts/uitest.py`.
Run `python3 scripts/check-ink-tools.py` and `python3 scripts/store_shots.py --plan`
before and after updates. Stop on a mismatch. Replace the files listed in
`scripts/ink_tools.lock.json` and the manifest together from a single verified Ink Tools
delivery. Keep that change separate so reverting it restores the previous version.
UI and Tools versions are independent.

## Testing

See [product behaviors](ACCEPTANCE.md) and [how to choose and run checks](docs/TESTING.md).
Start with `python3 scripts/test.py check`. Results are local to each invocation.

## Run from scratch
```bash
scripts/device-info.sh     # confirms adb sees the Kompakt and prints API level / screen
scripts/run.sh             # build debug APK, install, launch
scripts/shot.sh home       # screenshot -> screenshots/home.png
```
For a compile check without a device: `source scripts/env.sh && ./gradlew :app:assembleDebug`.

## Release APK (for InkApps)
Releases are made by GitHub Actions: release-please keeps a `chore(release): vX.Y.Z` pull request with the next version
(`version.txt`) and changelog, and merging it builds, signs, verifies and stages `<slug>-X.Y.Z.apk` as a GitHub
Release draft. After signed acceptance, publish that draft under the release authorization. Upload those same bytes
to InkApps. Each app has its own signing key, kept in the
GitHub `release` environment and backed up offline; `scripts/make-keystore.sh` creates it once per app.
Steps, first-release setup and the key rules: [docs/RELEASING.md](docs/RELEASING.md); published fingerprint:
[SECURITY.md](SECURITY.md).

Debug builds add the `.debug` suffix to the package, so they can sit next to the release build installed
from InkApps (different signing keys would otherwise conflict).

## Icons
The launcher icon on the phone comes from the APK (`app/src/main/res/drawable/ic_launcher_foreground.xml`). The
InkApps store icon is a separate image uploaded in the Developer Portal and is shown only in the store; it never
reaches the APK. As in Google Play, the store draws its own border: a 100 px tile with a 3 px border and radius 24,
the upload shrunk to 70 px inside. **The store icon is the glyph alone, with no border**, or the border appears twice.

- Source `store/store.svg`: the launcher glyph without its frame, about 68 of 100 (extent 16 to 84), black on white,
  an empty 8 px band along every edge. Change it together with the launcher glyph.
- `python3 scripts/store_icon.py export` writes `store/icon-100.png` (headless Chrome with its anti-aliasing, 8-bit
  RGB; no black-and-white threshold, it leaves jagged edges; 1-bit PNGs upload but show blank). `check`, also in CI,
  verifies size, mode and the empty edge.
- Themed icons (Android 13+) tint the `<monochrome>` layer of `mipmap-anydpi/ic_launcher.xml` using only its alpha
  channel. That layer is `drawable/ic_launcher_monochrome.xml`: the mark alone, **without a filled frame** (a filled
  frame, even a white one, has alpha 1 and turns the whole icon into one solid shape). If the launcher icon has a
  frame, keep it out of this file. `python3 scripts/launcher_icon.py check`, also in CI, rejects light fills and
  a layer that covers too much of the canvas (renders it with headless Chrome). Look at it before a release in a
  launcher with themed icons (emulator API 33+).

## Benchmark
```bash
adb install -r <slug>-<version>.apk           # from the GitHub release
scripts/bench.sh                      # this app: the .test build (./gradlew :app:installMinifiedTest first)
scripts/bench.sh <pkg> <activity>     # e.g. a Views baseline for comparison
```

## Project layout
- `app/src/main/java/<package>/MainActivity.kt`: Activity, locale, preferences and system bars.
- `app/src/main/java/<package>/ui/App.kt`: screen state, navigation, Back.
- `app/src/main/java/<package>/ui/*Screen.kt`: stateless screens with previews.
- `app/src/main/java/<package>/AppConfig.kt`: developer, contact, tip jar and the About header.
- `scripts/`: `run.sh`, `shot.sh`, `device-info.sh`, `bench.sh`; release key: `make-keystore.sh`;
  checks: `i18n_check.py`, `check-init.py`, `licenses.py`; icons: `store_icon.py`, `launcher_icon.py`;
  device tests on the `.test` app: `uitest.py`, `l10n_shots.py`, `store_shots.py`, `upgrade_test.py`; `init-app.sh` once per app.
- `store/`: the InkApps store icon (`store.svg` source, `icon-100.png` upload).
- `.github/`: CI (PR title, lint, tests, builds), Release (release-please, signing, GitHub Release), Dependabot,
  issue and pull request templates; `release-please-config.json` and `.release-please-manifest.json` in the root.
- `AGENTS.md`: rules for coding agents (E Ink, MMD, dependencies), read by Codex and, through `CLAUDE.md`, by
  Claude Code. Local notes outside Git go to `AGENTS.local.md` (ignored).

## Decisions
- **Compose + MMD instead of Android Views**: the official Mudita Design System exists only for Compose.
  The Compose overhead (start time, RAM, APK size) can be measured with `scripts/bench.sh` against a Views baseline.
- **MMD v1, not MMD2**: MMD2 targets Kompakt 2 (Android 17) and is still in progress.
- **No navigation/DI libraries** until the app really needs them.
- **Header divider.** Keep the workaround in `AppHeader` until a fixed MMD version draws a single
  3 dp line matching the native apps. Compare Home and a secondary screen before removing it.
- **About as in Unfurling (5.12.2026).** About fits one screen; Privacy, Terms and Licenses are separate screens, and
  each licence text opens as its own document with a back arrow and system Back, instead of expanding in a long list.
  The header shows either the app icon or the app's own illustration (`AppConfig.ABOUT_HEADER`).
- **Runtime licences are generated.** `scripts/licenses.py` writes the notices of every release library to
  `res/raw/license_runtime.txt`, shown as "Runtime libraries" in Licenses; rerun it after dependency changes.
- **Releases by release-please and CI signing.** One conditional authorization covers the release. Check the signed
  draft before publication. The
  key lives in the GitHub `release` environment limited to `main`, the APK is built without it and signed in a separate
  job. Replaces the earlier local `release.sh` signing.
- **One signing key per app (6.12.2026).** A leak affects one app, an app can be handed over alone, and apps with
  personal data do not share a key with others; with CI signing an extra key costs no work per release. A released
  app keeps the key it has, because Android rejects updates signed with another key (docs/RELEASING.md).
- **Shell kept from Unfurling, its domain left out.** AppTheme supports dark colors. The template omits
  the appearance setting, domain screens and data, and the original EN/PL-only language list.

## Known issues
- No official Kompakt emulator. A standard AVD (API 31, 480×800) helps with layout only and does not show
  E Ink refresh, ghosting or Mudita buttons.

## Shared application shell

Home opens Settings. Language and About return to Settings. Tip jar returns to the screen that
opened it. A licence document returns to Licenses, then About. The starter offers the light theme.
Language and vibration preferences survive a fresh launch.

### Choose a screen

Start from the user’s task. Decide what Back, cancellation and interruption should preserve.
Keep the shared settings accessible even when the product needs a different home layout.
Open `ui/ScreenPreviews.kt` in the debug source set for optional Compose examples. Their sample
labels and empty callbacks stay out of release builds. Use translated resources and real events
when adapting a pattern.

| Need | Starting point |
|---|---|
| Home or first use | Supply `App(homeContent = { … })`. See `EmptyHomePreview` for one action below an empty state. A board or counter can replace Home entirely. |
| Child screen | `SecondaryLayout` supplies Back, title and actions. Use `AppHeader` for a custom main bar. Keep titles to one line and name each icon by its effect. |
| List or single choice | Follow Settings and Language. Use one accessible target per row, expose the switch or selection state and align `DottedDivider` with the text. Keep the last row reachable with large text. |
| Edit | See `EditPreview`. Keep a draft separate from committed data. Enable Save only when valid. Route X and system Back to the same cancel event. Protect substantial work before discarding it. |
| Irreversible action | See `ConfirmPreview`. Identify the item and consequence, emphasize Cancel and prevent repeated submission. A short in-place panel must intercept touches over the underlying content. |

Use MMD text roles and copy the style for variations to preserve Lato. Use titleLarge Black for
bar titles, bodyLarge for rows, bodyMedium for explanations and labelLarge Black for actions.
Start with 16 dp margins, 8 dp between related elements, 12 dp between stacked actions and
32 dp between settings groups. Reuse `HeaderIcon` and `ListRowHeight`. Keep touch targets at
least 48 dp for standard controls. Use Ink UI’s `AppButton` for the main action and local
`AppOutlinedButton` for alternatives. Disabled buttons keep their space and dotted outline.
See both action previews before changing states. The product owns its controls, illustrations,
number sizes and interaction model.

Back dismisses the innermost mode first. At Home let Android handle it. Clearing a query keeps
search open. Selecting a result ends search. Preserve relevant context across interruptions
without submitting or cancelling. Use `rememberSaveable` for restorable UI state and product
storage for work that must survive a fresh launch. Make continuing an activity a user choice.
If offering dark mode, persist the choice and pass it to both `AppTheme` and `applySystemBars`
at startup and on change. Check each offered theme, including the About icon and system bars.

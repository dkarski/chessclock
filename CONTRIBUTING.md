# Contributing

Bug reports and wording corrections are welcome. Include the app version, device/Android version, steps to reproduce,
and what you expected. Use synthetic data in examples and screenshots; please do not attach personal data or device
backups. For private security reports, see [SECURITY](SECURITY.md).

UI changes should follow MMD and the existing monochrome components (see [CLAUDE.md](CLAUDE.md)). Run
`scripts/i18n_check.py` after string edits, keep every language complete and preserve format arguments. No new
dependency should be added without a reason in [decisions](docs/DECISIONS.md).

Use a small work branch and describe the behavior changed and the checks performed. Commit messages are one or two
sentences in the passive voice; the pull request title follows the rules in [Pull requests](#pull-requests). See
[CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md) for participation guidelines.

## Build and check

On macOS, install Android Studio and the Android SDK (platform 35, build-tools 35 and platform-tools).
`scripts/env.sh` uses the bundled JBR; `KOMPAKT_JAVA_HOME` and `ANDROID_HOME` can override the defaults.
The build targets Java 17 and Android API 31 or later.

```sh
source scripts/env.sh
python3 scripts/i18n_check.py --quiet
python3 scripts/launcher_icon.py check   # themed icon: the monochrome layer must be the mark alone
./gradlew :app:lintDebug :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease
```

For device tests use the separate `.test` app, so the data of the `.debug` build stays untouched:

```sh
./gradlew :app:assembleDebug -PtestInstall
adb -s "$ANDROID_SERIAL" install -r "$(python3 -c 'import json,pathlib; p=pathlib.Path("app/build/outputs/apk/debug/output-metadata.json"); print(p.parent / json.loads(p.read_text())["elements"][0]["outputFile"])')"
python3 scripts/uitest.py smoke        # Home > Settings > Language/About and back, with screenshots
```

To check R8 on the device with the developer debug certificate:

```sh
./gradlew :app:assembleMinifiedTest
# app/build/outputs/apk/minifiedTest/chessclock-<version>-minifiedTest.apk: minified, non-debuggable, .test only
```

It is not a production build and must not be distributed as one. The unsigned `assembleRelease` compile check needs no
key. Release APKs are signed only by the Release workflow; see [releasing](docs/RELEASING.md).

Scripts for daily work: `scripts/device-info.sh` (confirms that adb sees the Kompakt), `scripts/run.sh` (build,
install, launch) and `scripts/shot.sh home` (screenshot). [Testing](docs/TESTING.md) explains how to choose checks,
and [product behaviors](ACCEPTANCE.md) lists them.

## Ink Shared

Ink UI supplies the dotted separator and primary action to keep their MMD styling and accessibility consistent.
Import `dev.dkarski.ink.ui.DottedDivider` and `dev.dkarski.ink.ui.AppButton` inside AppTheme. Pass localized text,
onClick and enabled from the screen. A custom modifier replaces the default full width. Keep outlined and header
actions, theme, resources, state and navigation in the app.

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

## Pull requests

Pull requests are squash-merged. The title becomes the commit on `main` and, for `feat`, `fix` and `perf`, a line in
the changelog. Titles follow [Conventional Commits](https://www.conventionalcommits.org/), checked by CI; release pull
requests of the bot are exempt.

| Type | Use for | Version |
|---|---|---|
| `feat` | a new or improved feature | minor |
| `fix` | a bug in a published version | patch |
| `perf` | a speed or memory improvement | patch |
| `docs`, `ci`, `build`, `chore`, `refactor`, `test` | everything else | none, not in the changelog |

`feat!:` marks a breaking change and makes a major release.

Write the subject for users, as one sentence in the passive voice that starts with a capital letter and has no final
period: `feat: Daily notes were added`, not `feat: add NoteStore`. Judge it against the latest published release:
clearer texts are `feat`, not `fix`, and a change to something new in the same unreleased version gets no line of its
own.

If a pull request has several user-visible changes, list them at the end of its description. Each line becomes a
changelog entry:

```text
BEGIN_COMMIT_OVERRIDE
feat: Daily notes were added
fix: The note list no longer jumps to the top after a language change
END_COMMIT_OVERRIDE
```

## Project documentation

- [Project layout and screens](docs/ARCHITECTURE.md)
- [Decisions and known issues](docs/DECISIONS.md)
- [Testing](docs/TESTING.md)
- [Releasing and signing keys](docs/RELEASING.md)
- [Translations of legal texts](docs/i18n/LEGAL_TEXTS.md)
- [Runtime dependency notices](docs/licenses/README.md)

Device commands require the intended `ANDROID_SERIAL`. Read [device readiness](docs/DEVICE.md) before installation or UI checks; build first and install on that serial only.

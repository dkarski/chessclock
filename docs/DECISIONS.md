# Decisions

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

# Architecture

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

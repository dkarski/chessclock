# Testing a change

Run from the checkout root with Python 3.9+. Before Gradle runs, use JDK 17+
and the [Ink UI repository setup](../CONTRIBUTING.md#ink-shared). With dependencies
cached, append `--offline` to run or ci. A fresh runner needs the pinned Ink UI
module including Gradle metadata. A missing dependency blocks the build.

| Change or question | First evidence | Extend when needed |
|---|---|---|
| A rule or boundary value | Focused JVM test | Exercise storage if representation changes |
| Text or layout | Translation check, compile, inspect affected screen with long text | Check accessibility, insets and touch targets. Use a human for legibility on E Ink |
| UI state | Native component or state test with an observable effect | Use a disposable Android install for system Back, process recreation and critical journeys |
| Persistence | Real files, damaged input and migration | Prove recovery after process death and upgrade from the previous version |
| Shared dependency | Check affected callers, contracts and build | Test the affected integration paths |
| Integration | CI checks catalog, initialization, resources, lint, JVM, unsigned release and disposable debug build | Report each artifact separately |

Keep routine checks focused. A regression test should fail for the intended
reason on a known defect. Use the existing device readiness procedure and
only authorized, disposable test data. CI never requires a device.

## Maintain the catalog

1. Add one entry to `behaviors.json` per product outcome. Keep its ID stable.
   List required layers in `requires`. Keep edge values in the tests.
2. Place `// behavior: navigation.settings` immediately before a Kotlin
   `@Test fun` in a matching top-level class and file, or
   `# behavior: navigation.settings` just before a top-level named flow
   in `scripts/uitest.py`. Expose the flow under the same CLI name.
   Use `manual` for a human judgment. Multiple tests can share an ID.
3. Run `python3 scripts/test.py catalog`, review the diff including removals
   and commit the regenerated file. Do not edit ACCEPTANCE.md directly.
   `check` validates required bindings and drift. It cannot assess assertions.

## Select and interpret evidence

- `python3 scripts/test.py list` shows the expected checks.
- `python3 scripts/test.py run navigation.settings` selects that ID's JVM tests.
  Omit the ID for all JVM tests. `ci` adds lint and an unsigned release build.
- For an authorized [ready device](DEVICE.md) with ANDROID_SERIAL set and a
  disposable .test APK already installed, use
  `python3 scripts/test.py run navigation.settings --system --apk FILE`.
  This checks the installed file hash first. Use `language.search` for clearing, cancellation and reopening after selection.
  Both flows reset test data.
- After actual human review, use `python3 scripts/test.py manual settings.readability --apk FILE --outcome passed --note "Device, conditions and observation"`.
  Use failed for a negative result. Do not infer this judgment from automated checks.
- `python3 scripts/test.py report` displays the last invocation. Each JSON
  summary points to its own file under build/ink-results. Preserve the relevant
  file or summary with the task before cleaning. A successful command covers
  its scope only. A missing, skipped or interrupted check is not a pass.

Before release or on explicit request, account for every required layer and
cross-feature journey, including applicable recovery, upgrade, localization,
accessibility and target-panel checks. Reuse earlier results only with their
source and reason. Compare relevant code, test, behavior, data, environment,
dependencies and risk. For artifact checks require the exact variant and
SHA-256. A changed checkout without identifiable inputs needs new evidence.
A .test run never proves a signed release upgrade. Do not retry flaky tests
until green. Investigate or obtain independent evidence.

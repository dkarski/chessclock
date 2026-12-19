# Releasing

One conditional authorization covers a specific version, scope and GitHub publication,
including the first release. Only the Release workflow signs. It stops at a draft.
An authorized maintainer or agent publishes that draft after acceptance.
Repository setup and store operations require their own authorization.

## Version and changelog

`version.txt` holds the version (X.Y.Z). `versionName` is read from it and `versionCode` is derived from it
(`1.2.3` becomes `1002003`). Do not edit it or `CHANGELOG.md` by hand: the release pull request updates both.

Pull requests are squash-merged and their titles follow Conventional Commits (checked by CI, see
[CONTRIBUTING.md](../CONTRIBUTING.md#pull-requests)). `feat` makes a minor release, `fix` and `perf` a patch release,
`feat!` a major release; the other types do not appear in the changelog.

## Release

1. Check the release-please PR against the actual changes, including hidden commit types.
   Check the version, manifest, notes and increasing version code. Use an existing successful
   Build on the exact PR head or dispatch CI on the release branch if the bot PR has no run.
   Resolve branch protection failures without bypass. Record the base, head and approved tree.
2. Complete candidate regression using applicable prior evidence. With authorization for this
   scope, squash-merge only the reviewed head on the unchanged base. Recheck the resulting tree.
   The tag and source can already be public. The workflow builds without the key, signs in
   isolation and attaches the APK and checksum to a draft.
3. Download both draft assets. Match the tag commit and SHA-256 to the trusted run summary.
   Verify the package, version, certificate against SECURITY.md and continuity with prior releases.
   Test this signed APK on disposable data. Verify clean install and core flows. For updates,
   check upgrades from supported installed versions including preserved data and settings.
4. Only after all required checks pass, recheck draft identity, tag and asset hashes and publish
   the existing draft (gh release edit with --draft=false). No second approval is needed within
   the authorized scope. Verify the public download against the accepted SHA-256.
   Stop on a gap, changed candidate, failed check or missing authorization.

### Recovery

Inspect the draft and run first. Resume acceptance for an existing verified APK. Never replace
assets. If upload was partial, reconcile against the original evidence before proceeding.
For an empty draft only, dispatch Release on main with the original tag and full commit after
resolving the cause. Repeat file-specific acceptance for a rebuilt file. Code changes after
tagging require a new version. Never rebuild a public release or move a tag.

## Publishing in InkApps

Use the verified public APK unchanged. Describe all changes since the last version confirmed
available in InkApps, including skipped versions. For the first entry describe the features.
Check the draft listing and icon, submit with authorization, then release after acceptance with
store authorization. Record actual availability separately from submission and acceptance.

## Signing

The signing key is not in the repository and not on any build machine. GitHub stores it in the `release` environment,
which only `main` can use, so pull request builds cannot read it. The release APK is built without the key; the signing
job runs no code from the repository (only the runner's Android SDK tools and the GitHub CLI) and signs only tags that
are part of `main`. Workflow actions are pinned to commit SHAs and updated by Dependabot.

| Name | Kind | Content |
|---|---|---|
| `RELEASE_KEYSTORE_BASE64` | secret | the keystore file, base64-encoded |
| `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD` | secrets | keystore credentials |
| `RELEASE_CERT_SHA256` | variable | SHA-256 of the signing certificate, lowercase hex without colons |

### Signing keys

**Every app has its own key**, created by `scripts/make-keystore.sh` as `~/.kompakt/<slug>.jks`. Never reuse the key of
another app:

- A leaked or lost key affects one app, not all of them.
- One app can be handed over to another maintainer or publisher without giving away the key of the others.
- Android lets apps signed with the same key share signature-protected permissions and trust each other; separate keys
  keep apps with personal data apart from the rest.
- In a CI release a key costs five values in one environment, so a separate key adds no work per release.

Every version of an app must be signed with the same key. Android rejects an update signed with another key, so users
would have to uninstall the app and lose their data. Therefore an app that was already released keeps its key even
when it differs from this rule, and its key is never replaced.

Keep an offline backup of every keystore and its password outside this computer (for example in a password manager and
on an encrypted external drive). The GitHub secret is not a backup: secrets cannot be read back.

## First release setup

Once per app, before its first release:

1. Create the key: `scripts/make-keystore.sh`. Back up the keystore and the password at once.
2. Create the `release` environment, limited to `main`:

   ```sh
   gh api -X PUT 'repos/{owner}/{repo}/environments/release' \
     -F 'deployment_branch_policy[protected_branches]=false' -F 'deployment_branch_policy[custom_branch_policies]=true'
   gh api -X POST 'repos/{owner}/{repo}/environments/release/deployment-branch-policies' -f name=main -f type=branch
   ```

   Add no required reviewers: the initial release authorization covers signing and conditional GitHub publication.
3. Add the secrets and the variable with the commands that `make-keystore.sh` printed.
4. Publish the certificate fingerprint in [SECURITY.md](../SECURITY.md).
5. In the repository settings allow squash merging only, delete head branches after merge and protect `main` with a
   rule that requires pull requests and the `Build` status check (rulesets need a public repository on the free plan).
6. Choose the first version. Without it, release-please continues from `version.txt`. For a first public `1.0.0`, add
   `"release-as": "1.0.0"` to the `"."` package in `release-please-config.json` and remove it after that release.

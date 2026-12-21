# Security

## Reporting a vulnerability

Report vulnerabilities privately through the repository's GitHub security advisories (Security > Report a
vulnerability), not in public issues. Include the app version and synthetic reproduction steps; do not send personal
data, backups, signing keys or passwords.

ChessClock has no network access, permissions or accounts. The most relevant issues are in how the app is built,
signed and released.

## Verifying a download

The SHA-256 fingerprint of the signing certificate is:

    0cb2709434be5436cc8a68edbf5fa290f9e4f958b42f4758985ae04947445f27

Every release is signed with the same key. To check an APK, run `apksigner verify --print-certs chessclock-X.Y.Z.apk`
(Android SDK Build-Tools) and compare the `SHA-256 digest` with the fingerprint above. The `.sha256` file attached to
each release only confirms that the download is complete.

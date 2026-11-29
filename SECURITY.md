# Security Policy

## Supported versions

| Version | Supported |
| --- | --- |
| 1.x (latest Release) | ✅ |
| `main` builds | ⚠️ development only, no security guarantee |

Only APKs published from the `Release` branch and signed with the Kasiel release key are supported.

## Reporting a vulnerability

Please **do not open a public issue** for a security problem.

Use GitHub's private vulnerability reporting:

1. Go to the repository's **Security** tab.
2. Click **Report a vulnerability** (or open
   <https://github.com/andiimdevlp/Kasiel-Player/security/advisories/new>).
3. Include the affected version, Android version, steps to reproduce and the impact.

You will get a response as soon as possible. Please allow time for a fix before public disclosure.

## What is in scope

- The in-app updater (download, checksum, signature verification, installer intent).
- Permissions and data access (MediaStore, notifications, package installation).
- Signing and release automation.
- Any path that could leak user data or execute unintended code.

## How updates are protected

The app only installs an APK after all checks pass:

1. The download URL must be HTTPS on `github.com` or a `*.githubusercontent.com` host, including
   every redirect.
2. The SHA-256 must match the hash published in the release's `SHA256SUMS.txt`.
3. `PackageManager` must report the package `com.kasiel.player`.
4. The new `versionCode` must be higher than the installed one.
5. The APK signer certificate must match the installed app's signer exactly.
6. Android still shows the system installer confirmation — nothing is silent.

If any check fails, the file is deleted and the install is not offered.

## Secrets

- No keystore, password or token is committed to the repository or its history.
- Release signing uses four encrypted GitHub Actions secrets:
  `KASIEL_KEYSTORE_BASE64`, `KASIEL_STORE_PASSWORD`, `KASIEL_KEY_ALIAS`,
  `KASIEL_KEY_PASSWORD`.
- Workflows never echo secrets; GitHub masks them in logs.
- The release workflow verifies the expected certificate fingerprint before publishing.

If you believe a secret leaked, contact the maintainer privately. Rotating the signing key breaks
in-place updates for installed users (Android requires the same signer), so this must be handled
carefully.

## Privacy

Kasiel Player has no accounts, ads, telemetry or analytics. Network access is limited to:

- cover art search (iTunes Search API, Deezer API);
- update metadata and APK download from GitHub Releases.

User audio never leaves the device.

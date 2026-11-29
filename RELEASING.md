# Releasing Kasiel Player

## Branch model

```
main ────●────●────●────●──►  development (CI: tests + debug APK only)
          \    \    \    \
           \    \    \    └─►  merge into Release
            \    \    \             │
             \    \    \            ▼
              \    \    \      GitHub Actions
              \    \    \      - version 1.0.<run_number>
              \    \    \      - versionCode <run_number>
              \    \    \      - signed APK + SHA256SUMS.txt
              \    \    \      - tag v1.0.<run_number>
              \    \    \      - GitHub Release
```

- **`main`** is where development happens. Pushes run tests and upload a debug APK artifact.
- **`Release`** is the only branch that publishes versions. Every push to it triggers
  `.github/workflows/release.yml`.

The app update checker reads the latest GitHub Release, so a push to `Release` is what makes an
update available to users.

## Prerequisites

The repository must have these **Actions secrets** (Settings → Secrets and variables → Actions):

- `KASIEL_KEYSTORE_BASE64` — the release keystore, base64-encoded
- `KASIEL_STORE_PASSWORD`
- `KASIEL_KEY_ALIAS`
- `KASIEL_KEY_PASSWORD`

The workflow fails early if they are missing. It also verifies the APK certificate fingerprint
before publishing.

> Keep an offline backup of the keystore and passwords. Losing them means you cannot update
> installed users in place, because Android requires the same signer certificate.

Do **not** commit `keystore.properties`, `*.jks` or `*.keystore`; `.gitignore` covers them.

## Cut a release

```bash
git checkout main
git pull origin main
# run tests locally if you want
./gradlew :app:testDebugUnitTest

git checkout Release
git pull origin Release
git merge --ff-only main        # or open a PR from main to Release
git push origin Release
```

The push triggers the workflow. It will:

1. set `versionName = 1.0.<github.run_number>` and `versionCode = <github.run_number>`;
2. run unit tests;
3. build a minified release APK;
4. verify the APK is signed with the expected certificate;
5. tag the commit as `v1.0.<run_number>`;
6. create a GitHub Release with the APK and `SHA256SUMS.txt`.

Check the **Actions** tab and the new Release. The app will detect it on the next launch (or via
**Ajustes → Atualizações**).

## Local signed build

Put your signing values in `keystore.properties` (git-ignored) or export the
`KASIEL_STORE_*` / `KASIEL_KEY_*` variables, then:

```bash
./gradlew :app:assembleRelease
```

Without signing configuration the release build falls back to the debug keystore. That is fine for
local testing and forks, but the artifact cannot update an installed signed release.

## Version scheme

`1.0.<run_number>` is generated from the GitHub Actions run counter. To change the major or minor
version, update the `Resolve version` step in `.github/workflows/release.yml`:

```bash
VERSION_NAME="1.1.${GITHUB_RUN_NUMBER}"
```

`versionCode` must always increase; `run_number` guarantees that.

## Updating the update-verification fingerprint

If you rotate the release key (unavoidable for existing users to reinstall), update the expected
fingerprint in `.github/workflows/release.yml`:

```text
6fa2632101f5da235322c3a70a62a13eb11bb192d73c93441077159640aa60fb
```

Compute it with:

```bash
apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk
```

## Rollback

Delete the broken GitHub Release and tag, then push a fix to `Release` (a new run number creates a
new version). Users who already installed the broken version need a build with a higher
`versionCode`.

## Secrets hygiene

- Never print a secret in a workflow step; GitHub masks them, but avoid `echo` anyway.
- Do not add secrets to pull requests from forks — they are not available by design.
- Review workflow changes before merging; the release workflow has `contents: write` permission.

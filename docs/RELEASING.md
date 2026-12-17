# Releasing

Pushing a tag that starts with `v` and a number (`v1`, `v1.2`, `v1.2.3`, `v1.2.3-rc.1`) runs
`.github/workflows/release.yml`. Creating a release with a new tag in the GitHub UI does the
same thing, because that pushes the tag.

The workflow builds the **latest commit on the default branch** (not the tagged commit),
signs the APK, and attaches it to the release. Tags with a `-suffix` are published as
pre-releases.

## What a tag turns into

| tag | versionName | versionCode |
| --- | --- | --- |
| `v1` | `1.0.0` | `10000` |
| `v1.2` | `1.2.0` | `10200` |
| `v1.2.3` | `1.2.3` | `10203` |

`versionCode = major * 10000 + minor * 100 + patch`, so keep minor and patch at 99 or lower.
The workflow rewrites the `versionCode` and `versionName` lines in `app/build.gradle.kts` on
the runner before building (nothing is committed back), so you never edit them to release.
Android only installs an update when `versionCode` goes up. Local builds use the values
checked into `app/build.gradle.kts`.

## Cutting a release

1. Optionally add a `## [X.Y.Z]` section to `CHANGELOG.md`. Its body becomes the release
   notes. Without one, GitHub generates notes from merged commits and pull requests.
2. Tag and push (or draft a release with a new tag in the GitHub UI):

   ```bash
   git tag v1
   git push origin v1
   ```

3. Watch **Actions > Release**. The APK, `SHA256SUMS.txt` and the third-party notices zip
   appear under **Releases** when it finishes. If you created the release in the UI first,
   the files are attached to it and your notes are kept.

To try the pipeline without publishing anything, run **Actions > Release > Run workflow**
(optionally with a branch name to build). It builds a signed release APK and uploads it as a
workflow artifact only, as a plain `.apk` (not a zip), next to `SHA256SUMS.txt`, the notices zip
and the R8 `mapping.txt`. If a build fails, the Gradle error is shown as an annotation on the run.

## Repository secrets

| Secret | Value |
| --- | --- |
| `RELEASE_KEYSTORE_BASE64` | the release keystore, base64 encoded (`base64 -w0 release.keystore`) |
| `RELEASE_KEYSTORE_PASSWORD` | keystore password |
| `RELEASE_KEY_ALIAS` | key alias |
| `RELEASE_KEY_PASSWORD` | key password |

Keep the keystore backed up somewhere safe. Android refuses updates signed with a different
key, so if it is lost, users have to uninstall before they can update.

## Local release build

Create `signing.properties` (gitignored) next to `settings.gradle.kts`:

```properties
keystore.path=release.keystore
keystore.password=...
key.alias=...
key.password=...
```

then run `bash ./gradlew :app:assembleRelease`. The output is in `app/build/outputs/apk/release/`.

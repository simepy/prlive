# Releasing

Each pushed `v*` tag runs the [Release workflow](../.github/workflows/release.yml): it builds the Android APK, signs it with the release key, and publishes a GitHub release named after the tag, with generated notes and the APK attached as `prlive-<version>.apk`. iOS has no file to attach: the app is distributed through the App Store.

## Once: the release key

Create the key, outside the repository:

```bash
keytool -genkeypair -v -keystore prlive-release.jks -keyalg RSA -keysize 4096 -validity 10000 -alias prlive
```

Keep the file and its passwords safe, with a backup. Every update must be signed with this same key: without it, users can't update the app.

In the repository settings on GitHub, under **Secrets and variables** > **Actions**, add these repository secrets:

| Secret | Value |
|---|---|
| `PRLIVE_KEYSTORE_BASE64` | The key file in base64: `base64 -i prlive-release.jks \| pbcopy` on macOS |
| `PRLIVE_KEYSTORE_PASSWORD` | The keystore password |
| `PRLIVE_KEY_ALIAS` | `prlive` |
| `PRLIVE_KEY_PASSWORD` | The same password: keytool uses one password for both |

## Each version

1. In `androidApp/build.gradle.kts`, raise `versionCode` by one and set `versionName`, for example `1.0.1`.
2. Commit and push to `main`.
3. Tag that commit and push the tag:

   ```bash
   git tag v1.0.1 && git push origin v1.0.1
   ```

The release appears in a few minutes. The workflow stops if the tag doesn't match `versionName`.

To release a tag pushed before the workflow existed, or after a failed run, open **Actions** > **Release** > **Run workflow** and enter the tag. Delete its release first if one exists.

## A signed build on your computer

Release builds are signed when these environment variables are set, and unsigned otherwise:

```bash
PRLIVE_KEYSTORE_FILE=/path/to/prlive-release.jks PRLIVE_KEYSTORE_PASSWORD=… PRLIVE_KEY_ALIAS=prlive PRLIVE_KEY_PASSWORD=… ./gradlew :androidApp:assembleRelease
```

The APK is `androidApp/build/outputs/apk/release/androidApp-release.apk`.

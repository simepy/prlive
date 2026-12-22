# Releasing

Each pushed `v*` tag runs the [Release workflow](../.github/workflows/release.yml): it builds the Android APK, signs it with the release key, and publishes a GitHub release named after the tag, with generated notes and the APK attached as `prlive-<version>.apk`. iOS has no file to attach: the app is distributed through the App Store.

The same tag runs the [Server image workflow](../.github/workflows/server-image.yml): it publishes the server's Docker image to Docker Hub as `simepy/prlive-server`, tagged with the version (`1.1.0`), its major and minor (`1.1`) and `latest`. Pull requests that change the server only check that the image builds.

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

## Once: Docker Hub

In Docker Hub, under **Account settings** > **Personal access tokens**, create a token with **Read & Write** access. In the repository settings on GitHub, under **Secrets and variables** > **Actions**, add two repository secrets: `DOCKERHUB_USERNAME` with your Docker Hub username and `DOCKERHUB_TOKEN` with the token.

The first run creates the `prlive-server` repository on Docker Hub. Check that it is public, so that `docker compose pull` works without signing in.

## Each version

1. Set the new version, for example `1.0.1`, in both apps:
   - Android, in `androidApp/build.gradle.kts`: raise `versionCode` by one and set `versionName`.
   - iOS, in `iosApp/Configuration/Config.xcconfig`: set `MARKETING_VERSION` to the same version and `CURRENT_PROJECT_VERSION` to the same number as `versionCode`. The app and its widget both read this file; don't change the version in Xcode's **General** tab, which writes it into the project instead.
   - What's new, for F-Droid: add `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt` and the same under `fr-FR`, 500 characters at most.
2. Commit and push to `main`.
3. Tag that commit and push the tag:

   ```bash
   git tag v1.0.1 && git push origin v1.0.1
   ```

4. For iOS, open the tagged commit in Xcode, choose **Product** > **Archive**, then **Distribute App** to upload it to App Store Connect. App Store Connect refuses a build number it has already received.

The GitHub release appears a few minutes after the tag is pushed. The workflow stops if the tag doesn't match `versionName`.

To release a tag pushed before the workflow existed, or after a failed run, open **Actions** > **Release** > **Run workflow** and enter the tag. Delete its release first if one exists. For the server image, open **Actions** > **Server image** > **Run workflow** and enter the tag.

## F-Droid

F-Droid builds the app itself from each tag and compares its build with the APK of the GitHub release. If they match, it publishes the GitHub APK, signed with your key, so the F-Droid and GitHub versions can update each other. If they differ, F-Droid skips that version. Its store listing comes from `fastlane/metadata/android/`: title, descriptions, icon, screenshots and the changes of each `versionCode`.

To submit the app the first time:

1. On GitLab, fork [fdroiddata](https://gitlab.com/fdroid/fdroiddata) and create a branch named `fr.prlive.app`.
2. Add `metadata/fr.prlive.app.yml`, with the version, `versionCode` and full commit hash of the latest tag:

   ```yaml
   Categories:
     - Navigation
     - Public Transport
   License: Apache-2.0
   AuthorName: simepy
   SourceCode: https://github.com/simepy/prlive
   IssueTracker: https://github.com/simepy/prlive/issues
   Changelog: https://github.com/simepy/prlive/releases
   Donate: https://ko-fi.com/simepy

   AutoName: P+R Live

   RepoType: git
   Repo: https://github.com/simepy/prlive.git
   Binaries: https://github.com/simepy/prlive/releases/download/v%v/prlive-%v.apk

   Builds:
     - versionName: 1.2.0
       versionCode: 5
       commit: <full commit hash of v1.2.0>
       subdir: androidApp
       gradle:
         - yes
       rm:
         - server

   AllowedAPKSigningKeys: ada99943689c137eb027b55e8f64fe1db8b51aa37e724ea7fd69554261c6115d

   AutoUpdateMode: Version
   UpdateCheckMode: Tags
   CurrentVersion: 1.2.0
   CurrentVersionCode: 5
   ```

3. Check it with `fdroid lint fr.prlive.app` and `fdroid rewritemeta fr.prlive.app`, or let the fork's GitLab pipeline run.
4. Commit with the message `New App: fr.prlive.app`, push, and open a merge request on fdroiddata titled `New app: P+R Live`.

`AllowedAPKSigningKeys` is the SHA-256 of the release key's certificate, from `apksigner verify --print-certs prlive-<version>.apk`.

After that, F-Droid finds each new `v*` tag by itself and builds it. Keep the release build reproducible: the same commit must give the same APK, apart from the signature.

## A signed build on your computer

Release builds are signed when these environment variables are set, and unsigned otherwise:

```bash
PRLIVE_KEYSTORE_FILE=/path/to/prlive-release.jks PRLIVE_KEYSTORE_PASSWORD=… PRLIVE_KEY_ALIAS=prlive PRLIVE_KEY_PASSWORD=… ./gradlew :androidApp:assembleRelease
```

The APK is `androidApp/build/outputs/apk/release/androidApp-release.apk`.

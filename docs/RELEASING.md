# Versions and releases

**One release per batch of work.** Features land in `develop` and ship together; don't release
after every pull request. **Always ask the owner before publishing**: a release is installed on
the child's phone by the in-app updater.

Steps, once the owner agrees:

1. **Version**, on a `release/<versionName>` branch from `develop`. In `app/build.gradle.kts`, add 1
   to `versionCode` and raise `versionName`:
   - minor (`0.1.0` → `0.2.0`) for new features;
   - patch (`0.2.0` → `0.2.1`) for fixes only.
2. **Notes.** Write `release-notes/<versionName>.md`, the text of the update dialog and of the
   GitHub release. It has an `## EN`, an `## ES` and an `## CA` section (the app shows the one
   matching its language), each with one bullet per user-visible change as `- **Topic**: what changed.`,
   short and written for the person using the app.
3. **Check.** Tests and the release build pass (see [Build and test](WORKFLOW.md#build-and-test)).
4. **Commit** `chore(release): <versionName>` and open a pull request into `develop`; the owner
   reviews and merges it.
5. **Into master through a pull request, then tag.** The ruleset blocks direct pushes to `master`
   too, so the release goes in as a pull request from `develop`, which the owner merges:
   ```
   gh pr create --base master --head develop --title "chore(release): <versionName>"
   ```
   Once it's merged, tag the merge commit and push the tag:
   ```
   git checkout master
   git pull
   git tag v<versionName>
   git push origin v<versionName>
   git checkout develop
   ```
6. **Publish**, in PowerShell from the repository root, with `master` checked out at the tag:
   ```
   git checkout v<versionName>
   $env:GH_TOKEN = gh auth token -u enylrad
   powershell -NoProfile -ExecutionPolicy Bypass -File scripts\publish-release.ps1
   git checkout develop
   ```
   The script runs the tests, builds the signed APK, installs and opens it on an emulator (AVD
   `Test_Phone`, never a real phone), creates the GitHub release with the APK and the notes, and
   then **removes the APK from every release older than the newest three**: the releases, their
   notes and tags stay, as the version history. It refuses to run
   if the tag isn't pushed, `HEAD` isn't the tag, the tag isn't on `master`, or the tree has
   changes.
   - **Start the emulator first.** If the script has to boot it, it can hang.
   - **Run it as its own `powershell` process, without redirecting its output.** It sets
     `$ErrorActionPreference = "Stop"`, and Gradle prints a harmless "Failed connection handshake"
     on stderr; inside another session or with `2>` that line becomes a fatal error.
7. **Confirm:** `gh release list -R enylrad/Azucarillo` shows the new release as *Latest* with the
   APK, and only the newest three still have one. Close the emulator with `adb emu kill`.

The first install on the child's phone is by hand (the APK from the release). From then on the
in-app updater does it: the repository is public, so it reads the releases without any token.

## Secrets

What each credential is, where it lives, and what someone holding it could do. None is ever in
the repository.

| Secret | Lives in | If it leaks |
| --- | --- | --- |
| Signing keystore | `keystore/` and `keystore.properties`, on the owner's PC and its backup. | APKs that install over Azucarillo as updates. Can't be revoked: guard it. |
| Family key (in the pairing QR) | The family's phones, sealed with `TokenCipher` in `datastore/sync.preferences_pb`. | Reading that child's shared records. Revoke it with "New code" on the child's phone. |
| `app/google-services.json` | The owner's PC, next to the keystore. | Not a secret by itself (it names the Firebase project); access is enforced by the rules and the encryption. Kept out of the repository anyway. |

Losing the keystore means no later version can be installed over the current one, so the owner
keeps a backup of `keystore/` and `keystore.properties`.

Phone stores that hold a credential are left out of Android backups (`backup_rules.xml`,
`data_extraction_rules.xml`); keep it that way for any new one, and seal it with `TokenCipher`.
**Nothing goes to Google's cloud backup**: the app's own backup files keep the data. The rotation
and the injection history do travel in a device-to-device transfer (cable or Wi-Fi, local), so a
new phone set up from the old one keeps them. The automatic
backup's folder permission (`datastore/backup.preferences_pb`) is left out too: it doesn't survive
a reinstall. So is the updater's store (`datastore/updater.preferences_pb`), which only tracks this
install's checks; versions before 0.5.0 kept a GitHub token there, deleted on the first start.

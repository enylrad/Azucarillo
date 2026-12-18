# Firebase (sharing with the parents' phones)

`core:sync` shares the child's data through Firestore; its access rules are in
`firebase/firestore.rules` and `firebase.json` points the CLI at them.

- **Without `app/google-services.json` the app builds the same** with sharing unavailable, so
  tests and debug builds don't need it. The release build for the child's phone needs it.
- **Setting up** (once, done with the Firebase CLI logged in as the owner): create the project
  and the Android app (`firebase projects:create`, `firebase apps:create android ... --package-name
  es.enylrad.azucarillo`), save the app's config to `app/google-services.json` (`firebase
  apps:sdkconfig`), point `.firebaserc` at the project (neither file is committed), and run
  `firebase deploy --only auth,firestore:rules`. `firebase.json` turns on anonymous sign-in and, on
  the first deploy, creates Firestore in `eur3` (Europe; it can't be moved later). Right after
  creating a project that deploy fails with a 403 for a few minutes while the Firestore API
  switches on.
- **Rules change → test them** in the emulator (Java from Android Studio on the `PATH`):
  ```
  firebase emulators:exec --only firestore --project demo-azucarillo "npm --prefix firebase/test test"
  ```
  Run `npm ci` in `firebase/test` first. CI runs these tests on every pull request too. Deploying
  the rules is publishing: ask the owner.
- **Trying sharing on two emulators** without a Firebase project: start the local emulators
  (`firebase emulators:start --only firestore,auth --project demo-azucarillo`), build with
  `./gradlew.bat :app:assembleDebug -Pazucarillo.firebaseEmulator=127.0.0.1`, and on each
  emulator run `adb reverse tcp:9099 tcp:9099` and `adb reverse tcp:8080 tcp:8080`. Apps can't
  use `10.0.2.2` here: they go out through the emulator's Wi-Fi, which doesn't reach the PC. A
  debug build shows a field to paste the pairing code (`azucarillo://pair?...`) instead of
  scanning it.
- **A parent's phone only looks** (`SyncRepository.parentMode`): its data is a mirror of the
  child's, so home, control and settings hide every action that changes it, and the child's meal
  reminders don't ring there. Unlinking deletes the mirror, and so does starting a parent's phone
  that follows no family (restored from a backup, which never carries the family key).
- **A parent's phone warns about a missed injection** (`MealReminders`, Settings → Alerts): an
  alarm at each of the child's meal times plus the parent's wait (30, 60 or 90 minutes) fetches
  the latest data, then notifies if that meal still has no injection. It runs on the parent's
  phone, so no server ever sees the data or needs a key.
- **Every linked phone sees the others**, and a parent's phone notifies when a new one links, so
  a phone nobody expected doesn't go unnoticed. The fix for an unknown one is "New code".
- Shared documents are the backup format split by month (`SyncDocuments`), so the [saved data
  must keep loading](../CLAUDE.md#constraints-that-shape-every-feature) rule covers them too.

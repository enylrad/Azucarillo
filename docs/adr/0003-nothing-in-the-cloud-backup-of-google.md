# 0003. Nothing goes to the cloud backup of Google

Date: 2026-12-05 · Status: accepted

## Context

Android copies the data of an app to the Google account unless the app says otherwise, and at first only the credentials
were left out. After a reinstall it brought back the role, the rotation and the history, so the welcome screen was
skipped and there was no way to start clean. It also left a copy of the child's health data with Google, readable
whenever the phone has no screen lock (commit `d695c00`).

## Decision

- Nothing is included in the cloud backup, on any version of Android (`data_extraction_rules.xml`, `backup_rules.xml`).
- Moving to a new phone by cable or Wi-Fi still takes the rotation and the history, because it stays between the two
  phones. The family key, the folder of the automatic copy and the state of the updater do not go along.
- The app makes its own backups, in files the family keeps where it wants.

## Discarded alternatives

- **Leaving out only the credentials**, as before: the health data stayed with Google.
- **Not letting Android move the data to a new phone either.** The rotation would start again on every new phone.

## Consequences

- Losing the phone without a backup file loses the history. The automatic daily copy is there for that, and the family
  has to turn it on.
- A new file that holds a credential has to be added to both lists of exclusions.

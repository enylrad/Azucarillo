# Security

## Reporting a vulnerability

Report it privately through [GitHub's private vulnerability
reporting](https://github.com/enylrad/Azucarillo/security/advisories/new), not in a public issue. Never include the
child's real data: describe the problem, or reproduce it with made-up data.

## Dependency alerts left open

Dependabot alerts that stay open on purpose, why, and what will close them. Reviewed on 2026-12-07; check them again
on every bump of the dependency that brings them.

### In the app

| Alert | Package | Comes with | Why it stays open | Closes when |
| --- | --- | --- | --- | --- |
| #14 (high) | Guava 33.6.0-android | Firebase Firestore (`firebaseBom` 35.2.0, the latest) | The app never uses the affected deserialization: backups and shared data are JSON and ciphertext. Forcing Guava broke Android Lint. | A Firebase BOM brings Guava 33.7.2-android or later. |

### In the build only (never in the APK)

They run only on the developer's PC and in CI, with the project's own files as input.

| Alert | Package | Comes with | Why it stays open | Closes when |
| --- | --- | --- | --- | --- |
| #12 (critical), #13 (high) | Bouncy Castle bcprov 1.80.2 | Android Gradle plugin 9.5.2 (latest stable) | The build validates no outside certificate chains or ASN.1 data. | AGP brings bcprov 1.85 or later. |
| #8 (medium) | Bouncy Castle bcpkix 1.80.2 | Android Gradle plugin | Same as above. | AGP brings bcpkix 1.84 or later. |
| #6 (high) | jose4j 0.9.5 | Android Gradle plugin | The build reads no outside JWE content. | AGP brings jose4j 0.9.6 or later. |
| #5 (high) | jdom2 2.0.6 | Android Gradle plugin | The build reads only the project's own XML. | AGP brings jdom2 2.0.6.1 or later. |
| #4 (medium) | commons-lang3 3.16.0 | Android Gradle plugin | The build takes no outside input. | AGP brings commons-lang3 3.18.0 or later. |
| #10, #9, #7 (low) | logback-core 1.3.16 | ktlint 1.8.0 (latest), for its own logs | ktlint loads no outside logback configuration or serialized data. | ktlint brings logback 1.5.34 or later. |
| #2 (high), #1 (low) | @grpc/grpc-js 1.9.16 | `firebase` npm package, in `firebase/test` (even 13.4.0 pins ~1.9.0) | Only the Firestore rules tests use it, against the local emulator. | The `firebase` package brings @grpc/grpc-js 1.13.6 or later. |

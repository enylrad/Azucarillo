# Azucarillo

An Android app that tells a child with type 1 diabetes **where their next insulin injection goes**,
following the rotation templates their diabetes team gave them.

I built it for a friend's son. Rotating injection sites matters (injecting in the same spot over
and over damages the tissue and makes insulin absorb unevenly), but keeping track of it on paper,
five times a day, is a chore for a kid. Azucarillo turns it into one big, friendly screen: the next
point, drawn on the body, and a button to say it's done.

> [!IMPORTANT]
> **Read this before using it.**
>
> - **It's a personal project, made as a favor for a friend's family.** It was not designed, reviewed
>   or validated by doctors, nurses or any healthcare professional, and no medical criteria went
>   into it beyond copying the paper templates the family already had.
> - **It is not a medical device** and has no certification or approval of any kind.
> - **It gives no medical advice.** It only follows the rotation templates and choices the family
>   sets up; it never suggests doses, injection sites outside the templates or changes of
>   treatment. Your diabetes team decides how and where to inject, not this app.
> - **It can be wrong or fail**: a bug, a lost phone, a missed reminder. Don't rely on it as the
>   only record of injections.
> - **No responsibility is accepted.** It is provided "as is", without warranty of any kind, and the
>   authors are not liable for any harm or loss arising from its use (see the [license](LICENSE)).
>   Anyone who uses it, or copies and adapts it, does so at their own risk.

<table>
  <tr>
    <td align="center" width="33%">
      <img src="docs/screenshots/home.webp" width="240"
        alt="Home screen: today's meals, the zone picker and the next injection, right point 3 of the tummy, on the body and on the template">
      <br><sub><b>Home:</b> the next point, on the body and on the template</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/control-map.webp" width="240"
        alt="Control map: the body and the tummy template, each point colored by when it was last used">
      <br><sub><b>Control:</b> every point colored by how recently it was used</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/control-history.webp" width="240"
        alt="Control history: this month's injections grouped by day, with the meal, the time and the point">
      <br><sub><b>History:</b> where and when, day by day</sub>
    </td>
  </tr>
  <tr>
    <td align="center">
      <img src="docs/screenshots/fingers.webp" width="240"
        alt="Blood sugar check: the two hands with the next finger lit up, the ring finger of the right hand">
      <br><sub><b>Blood sugar check:</b> the next finger to prick</sub>
    </td>
    <td align="center">
      <img src="docs/screenshots/sites.webp" width="240"
        alt="Injection points: the tummy template with one point turned off">
      <br><sub><b>Points:</b> turn off the ones the family doesn't use</sub>
    </td>
    <td align="center">
      <img src="docs/screenshots/settings.webp" width="240"
        alt="Settings: a reminder for each of the five meals, each at its own time">
      <br><sub><b>Reminders:</b> one per meal, at its own time</sub>
    </td>
  </tr>
</table>

<sub>Screenshots with sample data, in the dark theme.</sub>

## What it does

- **Shows the next injection point** on a drawing of the body and of the template, as seen in a
  mirror (the child's left on the left of the screen), with big LEFT/RIGHT labels.
- **Follows the paper templates:** an abdomen template with two lobes of 7 points, and a 7-point
  template used for each thigh and each arm. Order: 1 left, 1 right, 2 left, 2 right… then back to
  the start. Points turned off are skipped.
- **Three zones, each with its own rotation** (tummy, arms, legs). The child picks the zone; only
  that one moves on.
- **Five injections a day,** one per meal, each with an optional reminder at its own time.
- **Blood sugar checks have their own rotation:** a drop on the main screen shows which finger to
  prick next, on a drawing of the two hands. Order: index left, index right, then the middle, ring
  and little fingers and the thumb. It never moves the injections, fingers can be turned off, and it
  records the finger and the time, never the reading.
- **Undo:** marking an injection or a check can be undone for a few seconds, and any recorded one
  can be fixed or deleted later.
- **Control:** a body map colored by how recently each point was used, and a monthly history. The
  blood sugar checks have the same, with the two hands as their map.
- **Parent mode:** a parent's phone, linked by scanning a QR code, follows the child's day
  read-only and can warn about a missed injection.
- **Backups** to a file the family chooses, plus a daily automatic copy.
- **Made for a child:** short, big text, a mascot, confetti when an injection is marked, light and
  dark themes. In English, Spanish and Valencian.

## Privacy

- **No accounts, no analytics, no ads.** Everything lives on the phone.
- **Sharing with a parent is end-to-end encrypted.** The child's phone seals every document with a
  family key that travels only inside the pairing QR code; Firebase only ever stores ciphertext.
  Phones sign in anonymously, and the Firestore rules (`firebase/firestore.rules`) keep strangers
  from even reading that ciphertext.
- **Backups are plain files** the user picks with the system file picker; the app never uploads them.
- The only other network call is the updater, which reads this repository's GitHub Releases.

## How it's built

Kotlin and Jetpack Compose, `minSdk` 26.

- **Multi-module, split by feature:** `app` → `feature:*` → `core:*`, with the shared build setup
  in `build-logic` convention plugins and every version in `gradle/libs.versions.toml`.
- **Its own design system** (`core:designsystem`): theme, color palette, spacing and motion tokens,
  and components. Features never use Material components directly. The body, the templates and the
  mascot are drawn in code.
- **The rotation rules are pure Kotlin** in `core:rotation/model`, fully unit-tested.
- Hilt with KSP, type-safe Navigation Compose, DataStore and Room, Firestore for parent mode.
- **Checked on every pull request:** unit tests, ktlint, Android Lint, the debug build and the
  Firestore rules tests run in CI, and the same Gradle checks in a pre-push hook.

The [architecture](docs/ARCHITECTURE.md), the conventions and the [release process](docs/RELEASING.md) are written down:
[CLAUDE.md](CLAUDE.md) says where each thing is.

## Building

Requires Android Studio with its bundled JDK.

```
./gradlew assembleDebug                       # debug build
./gradlew testDebugUnitTest :core:common:test # unit tests
./gradlew lintDebug ktlintCheck               # lint and code style
./gradlew ktlintFormat                        # fix the code style
```

Without `app/google-services.json` the app builds and runs the same, with parent mode unavailable.
To use parent mode, set up a Firebase project of your own (the steps are in [docs/SHARING.md](docs/SHARING.md))
and add its `google-services.json` to `app/`. Release signing reads `keystore.properties`. Neither
file is in the repository.

## Made with AI, reviewed by me

A good part of this code was written with an AI coding assistant (Claude Code). I decide what it
builds, review every change, and keep refining what doesn't sit right; the rules it has to follow
are the same ones written in [CLAUDE.md](CLAUDE.md) for anyone working on the code.

## Contributing

Found a bug or have an idea? [Open an issue](https://github.com/enylrad/Azucarillo/issues/new/choose), without any
real data about the child: issues are public. Pull requests from outside the project aren't accepted for now; forks
are welcome. See [CONTRIBUTING.md](CONTRIBUTING.md).

## License

Open source under the [MIT License](LICENSE): use it, copy it, adapt it for your own family.
The disclaimer above still applies to any copy.

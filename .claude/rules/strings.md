---
paths:
  - "**/res/values*/**"
---

# Texts

- **Strings.** All user-visible text lives in string resources of the module that shows it:
  - `res/values/strings.xml` in English, the default;
  - `res/values-es/strings.xml` in Spanish;
  - `res/values-ca/strings.xml` in Valencian, under the Catalan code `ca` (Android lists it as
    "Català"): Valencian forms (*punxada, xiquet, este, eixir*), not central Catalan.

  All three have exactly the same keys. Counted values use `<plurals>`. Text that must not be
  translated gets `translatable="false"` (such as the app name). Meal names follow Spain:
  *desayuno, almuerzo, comida, merienda, cena* and *desdejuni, esmorzar, dinar, berenar, sopar*.
  Apostrophes are escaped (`l\'app`). The mascot's bubble on home must fit on one line in every
  language.
- **Language** is not chosen inside the app: Android's per-app language setting does it
  (`generateLocaleConfig` in `app/build.gradle.kts`), and Settings links to that system page on
  Android 13+. A new language means a new `values-xx` folder in every module and adding it to
  `localeFilters`.
- **`LocalizationTest`** (in `:quality`) fails when a key is missing in any language or when Spanish
  or Valencian text appears in Kotlin sources under `src/main`.

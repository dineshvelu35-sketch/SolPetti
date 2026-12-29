# SolPetti (சொற்பெட்டி)

A lightweight, fully offline Tamil ↔ English dictionary and vocabulary-learning app for Android
8.0+ (API 26+), built with Kotlin, Jetpack Compose, Room, and DataStore.

No account, servers, or network access are required for any feature. The app ships with a
prepackaged, indexed dictionary database built from legally reusable public-domain and
open-licensed sources (see **Dataset & licensing** below).

## Status of this build

This project was authored and assembled in a development sandbox that has **no Android SDK and
no network access to Google/Maven repositories**. That means:

- The Kotlin/Compose/Room/DataStore/WorkManager source code was written carefully by hand but
  **could not be compiled against the real Android SDK in that environment**.
- The pure-logic domain code (language detection, Tanglish folding, spelling suggestion,
  spaced-repetition scheduling, achievement rules, quiz-question building - everything under
  `app/src/main/kotlin/com/solpetti/app/domain/`) **was** compiled and unit-tested locally using
  a manually assembled Kotlin/JVM toolchain (no Android dependency needed). **33 JUnit tests, all
  passing** - see `app/src/test/kotlin/.../domain/`.
  - Robolectric-based Room DAO tests (`app/src/test/kotlin/.../data/local/db/AppDatabaseRoomTest.kt`)
    and an instrumented launch smoke test (`app/src/androidTest/.../MainActivityLaunchTest.kt`)
    are written but need the Android SDK/emulator to run, so they execute only in CI.
- The GitHub Actions workflow in `.github/workflows/android.yml` builds this project with the
  real Android Gradle Plugin + SDK on every push: it runs the unit tests, assembles a debug APK,
  builds an **unsigned** release AAB, and (on a second job) runs the instrumented test on an
  emulator. Download the APK/AAB from that workflow run's **Artifacts**.
- Because of this, **no claim is made that the project currently builds cleanly in Android
  Studio/Gradle without first running it through CI (or a machine with the Android SDK) at least
  once.** Review feedback from that first real build should be treated as authoritative over
  anything asserted here.

## Architecture

- **UI**: Jetpack Compose (Material3), single Activity + Navigation Compose, 5-tab bottom
  navigation (Home, Dictionary, Practice, Saved, Settings). Custom "retro-pastel" design system
  in `ui/theme/` and `ui/components/` (cream background, teal/green/coral accents, thick borders,
  pill-shaped buttons) modelled on the supplied UI reference screenshots.
- **Dictionary data**: a single prepackaged, gzip-compressed SQLite file
  (`app/src/main/assets/solpetti_dictionary.bin`, ~41 MB compressed / ~136 MB uncompressed) is
  decompressed into app-private storage on first launch and queried directly with raw SQL
  (`data/local/dictionary/`). It is **intentionally not** loaded via Room's `createFromAsset`,
  because Room's pre-packaged-database path requires a compile-time schema identity hash that
  cannot be produced without a real Android/Room build - using it anyway risked a
  "pre-packaged database has an invalid schema" crash on first launch for every user. Querying
  the raw file directly sidesteps that entirely and is just as fast (the file has its own
  indices and an FTS4 virtual table).
- **User data** (favourites, collections, history, spaced-repetition progress, achievements,
  streaks): a separate Room database that Room creates fresh on every device, so its own schema
  hash is always self-consistent (`data/local/db/`).
- **Settings**: Jetpack DataStore Preferences (`data/datastore/`).
- **Search**: `domain/search/` - Unicode-range script detection, FTS4 full-text search, a
  prefix/Tanglish-transliteration path for Latin-script input, and Levenshtein-distance spelling
  suggestions when nothing matches.
- **Practice**: `domain/practice/` (pure question-building logic) + `domain/srs/` (a simplified
  SM-2 spaced-repetition scheduler) + `ui/screens/practice/`.
- **Notifications**: a self-rescheduling `WorkManager` chain for the daily "Word of the Day"
  reminder at a user-chosen time, re-armed after reboot/app update (`notification/`).
- **Backup/restore**: all user data + settings export to a single JSON file via the Storage
  Access Framework (no storage permission needed); a corrupt or foreign file is rejected
  cleanly instead of partially applied (`data/backup/`).

## Dataset & licensing

The bundled dictionary merges five sources, fetched programmatically via `git clone` (the only
externally reachable data channel in the build sandbox) and processed entirely offline by the
scripts in `pipeline/` (not shipped in the APK - dictionary processing happens once, at build
time, not at app runtime):

| Source | License | Rows contributed |
|---|---|---|
| Tamil Lexicon (University of Madras, 1924-1936) | Public domain | 153,439 senses |
| Winslow's Comprehensive Tamil and English Dictionary (1862) | Public domain | 86,027 senses |
| TamilVU English-Tamil Dictionary (Tamil Virtual University) | Government open resource | 58,584 rows |
| Open-Tamil `parallel_dictionary.json` (Ezhil Language Foundation) | MIT | 37,240 rows |
| rprabhu/TamilDictionary | MIT | 63,896 rows |

**After normalising Tamil Unicode (NFC), deduplicating on (headword, language, meaning), and
validating every row, the final merged database contains:**

- **395,383** total dictionary rows (senses)
- **200,202** unique (headword, language) pairs
- **123,654** unique Tamil headwords
- **76,548** unique English headwords
- 254,513 rows with a part-of-speech tag, 97,004 with an example sentence, 187,951 with a
  transliteration

**v1.2 (Dec 2026): everyday words with simple meanings.** `pipeline/augment_wiktionary.py`
(run by `.github/workflows/dictionary.yml`) adds Wiktionary entries from the kaikki.org extract
(CC BY-SA 4.0): 9,560 Tamil entries with short English glosses, 5,205 English words with their
common Tamil translations and 3,010 more Tamil words from those translations. Totals are now
**413,158** rows, **127,684** unique Tamil and **78,117** unique English headwords; 17,775 rows
carry simple meanings (rank 1-2) and are shown and quizzed first. Every Tamil row also gets a
`sound_key` so Tanglish spellings like "madikanini" or "nadigar" find மடிக்கணினி and நடிகர்.

Sources considered and **excluded** for licensing reasons: CRE-A (commercial), WHO_siddha
(specialist terminology, unclear redistribution terms), Fabricius 1972 revision (ambiguous
copyright), McAlpin (no clear provenance), PALS dictionary (unclear chain of custody).

**Synonyms and antonyms are not populated** in this release - no source among those reviewed
provided structured synonym/antonym data, and none was fabricated to fill the gap. The
`WordEntry` data model has no synonym/antonym fields; the UI does not surface that section.

Fonts: Noto Sans Tamil and Noto Sans (Google Fonts, SIL Open Font License 1.1 - see
`licenses/OFL-NotoSansTamil.txt` and `licenses/OFL-NotoSans.txt`), instanced from their variable
fonts into static Regular/Medium/Bold weights for broad API 26+ compatibility.

## Building

```
./gradlew assembleDebug          # debug APK
./gradlew bundleRelease          # unsigned release AAB
./gradlew testDebugUnitTest      # unit tests (including Robolectric Room tests)
./gradlew connectedDebugAndroidTest   # instrumented tests (needs a connected device/emulator)
```

Requires JDK 17 and the Android SDK (compileSdk/targetSdk 34). No API keys, accounts, or
network access are needed to build, run, or use the app - the only network access the project
itself ever needs is Gradle fetching its own dependencies.

## Known limitations

- Not yet compiled against a real Android toolchain anywhere in this authoring process; first
  real build happens in CI or on a developer machine. Treat any build error there as the next
  action item, not a surprise.
- Instrumented and Robolectric tests are written but unexecuted until CI/a real device runs them.
- No synonyms/antonyms (see above).
- "Global average" / other-users comparisons are intentionally not shown anywhere in the practice
  results screen, since the app has no server or analytics and fabricating such a number would be
  dishonest.
- Per-app interface language switching (English/Tamil) is implemented via a `Configuration`
  override in `MainActivity.attachBaseContext`, not `AppCompatDelegate`, to avoid pulling in the
  AppCompat library for this one feature; this covers the app's own screens but system dialogs
  render in the device's system language as usual.

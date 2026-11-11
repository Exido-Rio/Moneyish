# Moneyish

**Your money, lowkey.**

A privacy-first, 100% offline personal expense and budget tracker for Android.
No accounts, no analytics, no crash reporting, no network — the app does not
even declare the `INTERNET` permission. Everything stays on your phone, in an
encrypted database.

> UI direction inspired by the design language of modern fintech apps
> (clear hierarchy, generous whitespace, restrained color, purposeful motion).
> All branding, icons and layouts are original.

## Principles

- **Offline forever.** No `INTERNET` permission; no network code exists.
- **Private by default.** SQLCipher-encrypted database; the passphrase is
  wrapped by the Android Keystore and never leaves the device.
- **No silent data movement.** Backups are explicit JSON exports you create;
  `allowBackup="false"` so nothing leaks to cloud or device transfer.
- **Open source.** GPL-3.0-or-later, permissive dependencies only.

## Features (current)

- **Home hub** — animated "left to spend" gauge with breathing halo, today's
  spend, balance, recent transactions, monthly budget.
- **Flick-to-save keypad** — full-screen amount entry; flick the card **up to
  save income**, **down to save expense** (with a particle burst). Live Indian
  digit grouping, ‹ Today › date stepper, wavy month-total bands.
- **Categories done right** — a small curated set (Food, Transport, Health,
  Shopping, Housing, Financial, Lifestyle, Miscellaneous, Income) with icons;
  create your own with a 21-icon picker; duplicates blocked.
- **Activity calendar** — spend-sized bubbles per day, no-spend rings,
  no-spend banner, day detail with amount-sized payment bubbles, and recent
  past days as cards.
- **Insights** — W/M/Y periods, spend headline, income/balance cards,
  "where it went" animated category bars.
- **Encrypted storage** — Room + SQLCipher; passphrase wrapped by Android
  Keystore (no `EncryptedSharedPreferences`).
- **JSON export/import** — the only way data moves between phones
  (versioned schema; import replaces all data in one transaction).

### Roadmap

Category budgets & caps → Outlook money-tree screen → notification
auto-capture (debug-only spike first) → travel mode with manual FX →
settings screen → polish/release. See `docs/01-phase-plan.md`.

## Tech stack

| Layer | Choice |
|---|---|
| UI | Kotlin, Jetpack Compose + Material 3, single activity |
| Architecture | MVVM with `StateFlow`, repositories over DAOs |
| DI | Koin |
| Storage | Room 2.8 + SQLCipher (net.zetetic:sqlcipher-android) |
| Crypto | Android Keystore (AES-256-GCM key wrapping) |
| Serialization | kotlinx.serialization (backup JSON only) |
| Navigation | Navigation Compose + HorizontalPager hub |
| Font | Inter (static weights, bundled — see `docs/licenses/`) |
| Min SDK | 26 (Android 8.0) |

## Project structure

```
app/src/main/java/com/aditya/moneyish/
├── MoneyishApp.kt · MainActivity.kt
├── core/
│   ├── design/        # Color/Type/Shape/Theme/Motion + shared components
│   ├── database/      # Room: entities, DAOs, migrations, seed, passphrase
│   ├── data/          # Repositories
│   ├── money/         # Minor-units money math, periods (en-IN grouping)
│   ├── export/        # Backup DTOs + codec + manager
│   └── navigation/    # Routes + NavHost
└── feature/
    ├── home/          # Hub, pager, keypad, add/edit sheet
    ├── activity/      # Calendar + day detail
    └── insights/      # Period stats + category bars
```

## Build & run

Requirements: Android Studio (bundled JBR works) or JDK 17+, Android SDK 37.

```bash
./gradlew assembleDebug          # debug APK → app/build/outputs/apk/debug/
./gradlew installDebug           # install on connected device
./gradlew test                   # JVM unit tests
```

Open the project in Android Studio and press Run for the usual flow.

## Data & privacy details

- All money is stored as **signed-free integer minor units** (paise) with an
  ISO currency code and optional manual FX rate per transaction — no floats.
- Display uses the `en-IN` locale (Indian digit grouping like 1,00,000) and
  `java.util.Currency` fraction digits (INR 2, JPY 0).
- The database file is SQLCipher-encrypted; losing the Keystore key means the
  data is unrecoverable by design. Keep a JSON export if you care.
- `allowBackup="false"` + exclude-all backup rules: nothing is uploaded or
  transferred by the OS.

## License

- App code: **GPL-3.0-or-later** (see `LICENSE`).
- Inter font: SIL OFL 1.1 (`docs/licenses/Inter-OFL.txt`).
- Dependencies are Apache-2.0/BSD-style; license texts are kept alongside.

## Documentation

- `docs/begin.md` — original brief and hard principles.
- `docs/00-architecture-proposal.md` — approved architecture (v2).
- `docs/01-phase-plan.md` — phased build plan and gates.
- `docs/adr/` — architecture decision records.

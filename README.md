# Moneyish

**Your money, lowkey.**

A privacy-first, 100% offline personal expense, budget, and goal tracker for Android.
No accounts, no analytics, no crash reporting, and no network access — the app does not
declare the `INTERNET` permission. Everything stays on your device inside an encrypted database.

## Principles

- **Offline forever.** Zero `INTERNET` permission; no network client or telemetry exists.
- **Private by default.** SQLCipher-encrypted Room database; the database passphrase is
  wrapped by the Android Keystore and never leaves your phone.
- **Explicit data portability.** `allowBackup="false"` and backup exclusion rules prevent
  silent OS/cloud sync. Backups only exist as local AES-256-GCM snapshots or JSON exports you trigger.
- **Free & open source.** Licensed under **GPL-3.0-or-later** with open-source dependencies only.

## Features

- **4-Screen Hub & Floating Dock** — Swipe smoothly between **Home**, **Focus**, **Calendar**,
  and **Insights** via the floating dock, open **Settings** from Home's top-right gear icon,
  or long-press `+` for your 3 most recent notes.
- **Home & Safe-to-Spend Gauge** — 180° radial spend fan, pace indicator, unpaid bill reservation,
  conservative daily allowance, Top Spend & Next Bill cards, and full category breakdown.
- **Ambient Studio Keypad** — Tactile amount entry with Apple-style drag/flick gestures
  (**flick up for Income**, **flick down for Expense**), date & time stepper, quick notes,
  One-off tagging, and custom category creation with smart icon suggestions & color wheel.
- **Control Board** — Track **Savings Goals**, monthly **Category Caps**, **Quit Streaks**,
  and **Financial Habits**, and pin up to 3 priorities to your board and Insights.
- **Activity Calendar** — Category-colored spend bubbles, no-spend day rings, payment size
  bubbles, and a swipeable Day Timeline.
- **Insights & Money Flow** — Week/Month/Year analytics, Cash Flow, One-off toggle, Net Worth &
  Runway estimate, and an interactive Sankey **Money Flow** chart with shareable card export.
- **Appearance** — System, Light, and Dark themes and multi-currency support (`en-IN` and ISO
  currencies). *(Experimental Liquid Glass styling is kept in the codebase under
  `core/design/components/LiquidGlass.kt` but hidden in the UI via `LIQUID_GLASS_FEATURE_ENABLED`
  in `Theme.kt`; it will return later scoped to floating controls.)*
- **Local Auto-Capture & Reminders** — Optional 100% on-device notification listener for
  payment alerts (with Private Space support, UTR extraction, category inference, and an in-app
  Parser Tester), configurable recurring bill reminders, and Android Home Screen widgets (with
  optional amount masking).
- **App Lock & Encrypted Auto-Backups** — Biometric/PIN lock with configurable timeout,
  rolling hardware-encrypted local backups (last 3 `.mbak` snapshots), and portable JSON export/import.

> **Note on Local Message / Notification Parsing:** Auto-capture works offline by parsing
> incoming notifications from the apps you enable — Moneyish never connects to bank APIs.
> Because different apps (e.g. a UPI app and your bank app or SMS) can post separate alerts for the
> same payment, **local parsing may occasionally produce duplicates or miss unusual bank formats**.
> Moneyish matches identical UTR references and flags likely duplicates or self-transfers within a
> 3-minute window for 1-tap review (`Keep both` / `Remove` / `Exclude`) right on Home. Enable only
> the minimum payment apps you need.

## Screenshots

<table>
  <tr>
    <td align="center" width="25%">
      <img src="Docs/Screenshots/HomScreen.jpeg" alt="Home & Safe-to-Spend Gauge" width="210" /><br />
      <sub><b>Home &amp; Safe-to-Spend</b></sub>
    </td>
    <td align="center" width="25%">
      <img src="Docs/Screenshots/Add-Transaction.jpeg" alt="Ambient Studio Keypad" width="210" /><br />
      <sub><b>Add Transaction Keypad</b></sub>
    </td>
    <td align="center" width="25%">
      <img src="Docs/Screenshots/Focus.jpeg" alt="Focus Control Board" width="210" /><br />
      <sub><b>Focus Board</b></sub>
    </td>
    <td align="center" width="25%">
      <img src="Docs/Screenshots/Monthly-Log.jpeg" alt="Monthly Activity Calendar" width="210" /><br />
      <sub><b>Monthly Log Calendar</b></sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="25%">
      <img src="Docs/Screenshots/Insights.jpeg" alt="Insights & Cash Flow" width="210" /><br />
      <sub><b>Insights &amp; Analytics</b></sub>
    </td>
    <td align="center" width="25%">
      <img src="Docs/Screenshots/Moneyflow-Graph.jpeg" alt="Money Flow Sankey Graph" width="210" /><br />
      <sub><b>Money Flow Graph</b></sub>
    </td>
    <td align="center" width="25%">
      <img src="Docs/Screenshots/Settings.jpeg" alt="Settings & Privacy" width="210" /><br />
      <sub><b>Settings</b></sub>
    </td>
    <td align="center" width="25%">
      <sub>All 7 screens · 100% offline &amp; encrypted on-device</sub>
    </td>
  </tr>
</table>

## Editions & Roadmap

- **Moneyish FOSS (this repository)** — Always **GPL-3.0-or-later**, 100% offline, and free of
  `INTERNET` permission, accounts, trackers, or proprietary SDKs. Includes the full ledger,
  Safe-to-Spend gauge, Control Board, Insights, Money Flow, widgets, local rule-based auto-capture,
  and local encrypted backups.
- **Moneyish Pro *(Planned Paid Edition)*** — A future paid release to help fund development,
  planned to add:
  - **Encrypted Online Backup** — End-to-end encrypted cloud sync where only you hold the key.
  - **On-Device Custom ML Message Extractor** — A small custom-trained local ML model for parsing
    complex/non-standard payment notifications beyond regex rules.
  - **On-Device ML Smart Categorization** — Automatic category predictions learned locally on-device.

## Tech Stack

| Layer | Choice |
|---|---|
| UI | Kotlin, Jetpack Compose + Material 3, single activity |
| Architecture | MVVM with `StateFlow`, repositories over Room DAOs |
| DI | Koin |
| Storage | Room + SQLCipher (`net.zetetic:sqlcipher-android`) |
| Crypto | Android Keystore (AES-256-GCM key wrapping & auto-backup encryption) |
| Serialization | `kotlinx.serialization` |
| Navigation | Navigation Compose + `HorizontalPager` hub |
| Typography | Inter (bundled static weights, SIL OFL 1.1) |
| Min SDK | 26 (Android 8.0) · Target/Compile SDK 37 |

## Project Structure

```
app/src/main/java/com/aditya/moneyish/
├── MoneyishApp.kt · MainActivity.kt
├── core/
│   ├── data/           # Repositories (transactions, categories, budgets, goals, bills, settings)
│   ├── database/       # Room entities, DAOs, migrations, category seed, Keystore passphrase
│   ├── design/         # Color, typography, shapes, theme, Liquid Glass, gauges & components
│   ├── export/         # JSON backup codec/manager & encrypted rolling auto-backup manager
│   ├── money/          # Minor-unit money math, periods, Safe-to-Spend calculator
│   ├── navigation/     # Routes & NavHost
│   ├── notifications/  # On-device payment notification parser, bill reminders, channels
│   └── widget/         # Home screen AppWidget providers & graphics renderer
├── di/                 # Koin app module
└── feature/
    ├── activity/       # Calendar & day timeline
    ├── control/        # Focus pinboard (goals, caps, quit streaks, habits)
    ├── home/           # Home hub, pager, studio keypad, category & transaction sheets
    ├── insights/       # Period analytics, cash flow, net worth & runway
    ├── moneyflow/      # Sankey flow canvas & shareable card renderer
    ├── onboarding/     # First-run & replayable welcome tour
    └── settings/       # Settings hub, your money, capture, reminders, appearance, help & about
```

## Build & Run

Requirements: Android Studio (with bundled JBR / JDK 17+) and Android SDK 37.

```bash
./gradlew assembleDebug          # Build debug APK → app/build/outputs/apk/debug/
./gradlew installDebug           # Install on a connected device/emulator
./gradlew testDebugUnitTest      # Run JVM unit tests
```

> Release builds declare no signing key in the repository; configure your own keystore
> locally in `local.properties` (`signing.storeFile`, `signing.storePassword`,
> `signing.keyAlias`, `signing.keyPassword`) or Android Studio when publishing signed builds.

## Verify Official Releases

Official APK builds distributed via GitHub Releases are signed with the following certificate:

- **SHA-256 (colon-separated):**
  `95:FF:45:0E:6F:C5:2D:40:E9:F5:5C:10:2C:49:C3:4A:5C:FD:F5:3C:C4:03:75:BA:03:3D:02:F2:09:78:A6:87`
- **SHA-256 (`apksigner` hex):**
  `95ff450e6fc52d40e9f55c102c49c34a5cfdf53cc40375ba033d02f20978a687`

You can verify a downloaded APK locally using Android SDK `apksigner` (or tools like
[AppVerifier](https://github.com/soupslurpr/AppVerifier)):

```bash
apksigner verify --print-certs Moneyish.apk
```

Confirm the printed `Signer #1 certificate SHA-256 digest` matches the hash above before installing.

## Data & Privacy Architecture

- All monetary amounts are stored as integer **minor units** (e.g., paise/cents) paired with
  an ISO currency code — no floating-point currency math.
- The Room database is encrypted with SQLCipher using a random key wrapped by Android Keystore.
  If you move phones or uninstall, export a JSON backup first.
- `android:allowBackup="false"` with `backup_rules.xml` and `data_extraction_rules.xml` ensures
  the OS never uploads app data to cloud backups.
- A `<queries>` (`ACTION_MAIN` / `CATEGORY_LAUNCHER`) declaration is used instead of
  `QUERY_ALL_PACKAGES` so Settings → Auto-Capture → *Read payments from* can list your launchable
  payment/banking apps on-device; package lists never leave the device.
- Verbose diagnostic logs are gated behind `BuildConfig.DEBUG` so release builds do not write
  notification text or parsed merchant notes to `logcat`.

## Contributing & Security

- Contributions are welcome — see [CONTRIBUTING.md](CONTRIBUTING.md) before opening a PR.
- To report a security or privacy vulnerability privately, see [SECURITY.md](SECURITY.md).

## License

- Application source code: **GPL-3.0-or-later** (see [LICENSE](LICENSE)).
- Bundled Inter font: **SIL Open Font License 1.1**.
- Third-party libraries are open source (Apache-2.0 / BSD-style).

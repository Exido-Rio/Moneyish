# Contributing to Moneyish (FOSS)

Thanks for helping improve Moneyish! This repository is the **100% offline, open-source** edition of Moneyish.

## Core Project Rules

Please keep pull requests aligned with these non-negotiable principles:

1. **Offline forever (FOSS):** Do not add `android.permission.INTERNET`, analytics, crash reporters, ad SDKs, or proprietary closed-source dependencies.
2. **Exact integer currency math:** Represent monetary amounts in integer minor units (`Long`, e.g., paise or cents) alongside an ISO currency code. Never use `Float` or `Double` for balances or totals.
3. **Privacy in logs:** Never log raw notification text, transaction notes, merchant names, or account numbers without gating behind `if (BuildConfig.DEBUG)`.
4. **No secret or local artifacts:** Never commit `.jks`/`.keystore` files, `local.properties`, or personal notification dumps.

## Development Setup

- **IDE:** Android Studio (or Gradle CLI with JDK 17+ and Android SDK 37).
- **Build & test locally:**

```bash
./gradlew testDebugUnitTest assembleDebug
```

All existing unit tests must pass, and new parsing, money math, or state logic should include unit tests under `app/src/test/`.

## Contributing Notification Parser Rules

Improving `PaymentNotificationParser` is one of the highest-impact ways to help:

1. Add or refine patterns in `app/src/main/java/com/aditya/moneyish/core/notifications/PaymentNotificationParser.kt`.
2. Add **anonymized** test cases (replace real names, phone numbers, UPI IDs, and account digits with placeholders like `XXXX1234` or `merchant@bank`) in `app/src/test/java/com/aditya/moneyish/PaymentNotificationParserTest.kt`.
3. Verify OTPs, promotional messages, and failed/declined alerts remain rejected.

## Pull Request Checklist

- [ ] `./gradlew testDebugUnitTest assembleDebug` passes cleanly.
- [ ] No new `INTERNET` permission or non-FOSS dependency added.
- [ ] Any sensitive data in tests is anonymized.
- [ ] UI changes look clean in both **Light** and **Dark** themes.

## License

By contributing to this repository, you agree that your contributions will be licensed under the **GNU General Public License v3.0 or later (`GPL-3.0-or-later`)**, matching [LICENSE](LICENSE).

# Security Policy

Moneyish is designed to keep personal financial records strictly on your device.

## Security & Privacy Model (FOSS Edition)

- **Zero network surface:** The app does not declare `android.permission.INTERNET`.
- **Encrypted storage:** Room data is stored with SQLCipher using a randomly generated key wrapped by the Android Keystore (`android:allowBackup="false"` with explicit `backup_rules.xml` and `data_extraction_rules.xml`).
- **Encrypted local auto-backups:** `.mbak` snapshots use AES-256-GCM backed by the Android Keystore.
- **Release log hygiene:** Diagnostic logs that inspect notification payloads or backup metadata are gated behind `BuildConfig.DEBUG`.
- **Receiver hardening:** Internal alarm and action `BroadcastReceiver`s validate explicit intent actions before running work.

## Supported Versions

Security fixes apply to the latest code on `main` and the most recent tagged release.

## Reporting a Vulnerability

Please **do not** report security or privacy vulnerabilities in public GitHub issues.

Instead, report them privately using **GitHub Security Advisories** (**Security → Advisories → Report a vulnerability** in this repository) with:
- A clear description of the issue and potential impact
- Steps to reproduce (using anonymized sample data)
- Affected commit/version, if known

Thank you for helping keep users' financial data safe.

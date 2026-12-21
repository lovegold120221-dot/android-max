# Max OS Agent Release Guide

## 1. Build Variants

- **debug** (`com.maxos.app`): Debuggable APK with `ToolReceiver` broadcast hooks for offline testing (`./gradlew :app:assembleDebug`).
- **staging** (`com.maxos.app.staging`): R8-minified release configuration with diagnostic flags enabled for pre-release verification (`./gradlew :app:assembleStaging`).
- **release** (`com.maxos.app`): R8-minified production build with resource shrinking (`./gradlew :app:assembleRelease`). Uses `MAXOS_KEYSTORE` and `MAXOS_KEYSTORE_PASSWORD` environment variables or falls back to unsigned/debug signing when unreleased.

## 2. Pre-Release Checklist

Run the full verification pipeline before tagging any release:

```sh
node --test app/src/test/js/*.test.mjs
./gradlew :app:ktlintCheck :app:detekt :app:lintDebug :app:testDebugUnitTest :app:assembleDebug :app:assembleStaging
```

## 3. Core Architecture Guarantees

- **Standalone APK**: Zero Termux or external SSH daemon dependencies. Code tasks execute through `StandaloneCodeSandbox` and `WebSandbox`.
- **Direct Provider Security**: API keys live exclusively in Android Keystore-backed `EncryptedSharedPreferences`. Keys are transmitted only via HTTPS headers (or HTTP strictly restricted to local/LAN hosts) and are redacted from errors and telemetry.
- **Safety Boundaries**: `SafetyGuard` (`res/raw/safety_rules.json`), `ConfirmationBroker`, and `EffectJournal` enforce human confirmation holds, screen-change checks, and idempotent side-effect execution.
- **White-Label Compliance**: Verified by `BrandTest` across `ui/`, `overlay/`, `service/`, `core/`, and `audio/`.

## 4. Packaging & Signing

For signed distribution builds:
```sh
export MAXOS_KEYSTORE=/path/to/maxos-release.jks
export MAXOS_KEYSTORE_PASSWORD=...
./scripts/build-release.sh
```
Always bump `versionCode` and `versionName` in `app/build.gradle.kts` prior to tagging.

# Max OS Development Guide

## Prerequisites

- JDK 21 (Gradle daemon JVM toolchain pinned in `gradle/gradle-daemon-jvm.properties`)
- Android SDK platform `android-37.2` (compileSdk 37, targetSdk 35, minSdk 26)
- Node.js (for Studio three.js/renderer unit tests under `app/src/test/js/`)

## Verification Commands

```sh
# Format Kotlin sources
./gradlew :app:ktlintFormat

# Full CI gate
node --test app/src/test/js/*.test.mjs
./gradlew :app:ktlintCheck :app:detekt :app:lintDebug :app:testDebugUnitTest :app:assembleDebug
```

## Module Map

- `access/`: `MaxOsAccessibilityService`, `NodeAdapter`, `ScreenSnapshot`, `TextTyper`, `Strokes`, `TouchGestures`, `Ocr`
- `agent/`: `AgentTools`, `ToolRouter`, `ToolDeclarations`, `SafetyGuard`, `ConfirmationBroker`, `EffectJournal`, `Ledger`, `AutomationConfig`
- `brains/`: `ProviderConfig`, `ModelProvider`, `ProviderTelemetry`, `DirectModelClient`, `DirectModelRouter`, `GatewayRuntime`
- `coworkers/`: `Operator`, `ScreenFormatter`, `ScreenStateAnalyzer`, `ScreenDiff`, `ScreenExtractor`, `TargetMatcher`, `PlanTracker`
- `overlay/`: `OrbOverlay` (`OrbMood`, `OrbArea`), `FloatingEditor`, `ActionTrailOverlay`
- `observer/`: `Capability`, `CapabilityLedger`, `SqliteCapabilityDb`, `CapabilityObserver`, `ObserverAccess`, `Detection`
- `code/`: `CodeAgent`, `CodeSandbox` (`StandaloneCodeSandbox`), `CodeSkill`, `CodeZip`, `ScriptCommands`
- `ui/`: Jetpack Compose Material 3 screens (`OrbScreen`, `SettingsScreen`, `BrainsScreen`, `AutomationScreen`, `ObserverScreen`, `VaultScreen`, `StudioScreen`, `BrowserScreen`)

## Testing Conventions

- Time-dependent components (`Captioner`, `IdleEnder`, `ConfirmationBroker`, `ProviderHealthTracker`, `EffectJournal`, `CapabilityLedger`) accept an injectable `clock: () -> Long` lambda for deterministic unit tests.
- HTTP provider tests use `mockwebserver3.MockWebServer` without making external network calls.
- White-label isolation (`BrandTest`) forbids `"gemini"`, `"google"`, `"api key"`, or `"ai studio"` string literals in `ui/`, `overlay/`, `service/`, `core/`, and `audio/`. External provider copy belongs in `brains/ProviderConfig.kt` (`BrainsCopy`) or legal/disclosure resources.

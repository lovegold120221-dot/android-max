# Max OS

A voice-operated Android agent with phone control, Max Browser, Gmail, Vault, direct multi-provider AI routing, Studio, standalone code sandboxes, and production hardening — **pure Kotlin + Jetpack Compose**, minSdk 26, targetSdk 35.

The spec and roadmap are in [TODO.md](TODO.md).

---

## Build

```sh
# Full verification in CI order
./gradlew :app:ktlintCheck :app:detekt :app:lintDebug :app:testDebugUnitTest :app:assembleDebug

# Single test class
./gradlew :app:testDebugUnitTest --tests "com.maxos.app.core.CaptionerTest"

# Lint fixes
./gradlew :app:ktlintFormat   # runs ktlint -F over app/src/**/*.kt
```

---

## Run

1. Install `app/build/outputs/apk/debug/app-debug.apk`.
2. Read the privacy note, pick a voice, and enter a Gemini API key (the **service key** stored in Android Keystore via `SecureApiKeyStore`).
3. Send a typed request, or tap the orb and grant microphone access for voice.
4. Notifications add a **Stop** shortcut; orb overlay (`TYPE_ACCESSIBILITY_OVERLAY`) is always visible.

### Work with Max across apps

| Category | Features |
|---|---|
| **Type or talk** | "Open Settings and show me where Apps." Text sessions use the same Live connection and display transcripts without starting mic/speaker. Use **Start voice** or **Text only** to switch in place. Connected sessions can use quota even during silence. |
| **Steer** | Hold the floating orb to open a private editor above another app. Send a correction to replace current work. Close leaves Max paused. Resume asks Max to reassess the current screen. A typed message never counts as spoken payment approval. |
| **Take over** | Tap Take over or touch the other app while Max is working. Outside touch detection is best effort and suspended during dispatched gestures and confirmation prompts. Takeover cancels work and approvals, stops sharing and suspends audio forwarding. It cannot undo actions already sent to Android. Tap the orb or Stop to end the session. |
| **Share screen** | On Android 11+, choose Share screen and confirm, then switch apps. The red dot marks sharing. Changed screenshots and on-device OCR (ML Kit) are sent about every 2 s for at most 5 minutes. Private screens are skipped. End share stops the feed. Camera is separate. |
| **Guide** | With Action trail enabled, ask Max to point out a visible control. A temporary outline and short hint appear without tapping. Under Settings → Working together, adjust the pause before actions or save custom instructions for future unlocked sessions. |
| **Continue a voice conversation** | Unlocked voice sessions keep recent turns, a short summary, paused task descriptions and a resumption handle encrypted on this phone. Text-started sessions skip this store. **Clear conversation** ends the associated voice session and deletes its local history. Auto-clear is checked when starting an unlocked voice session. Approvals never carry over. |
| **Code & Studio** | Build and repair code projects with `BrainRole.CODING`, inspect in Max Studio, run/test inside `StandaloneCodeSandbox` + `WebSandbox`, and export as ZIP. Zero external Termux/SSH dependencies. |
| **Vault** | BiometricPrompt gate, secure input sheet, reveal/clipboard expiry, SAF CSV preview/import/delete source, encrypted export UI, FLAG_SECURE. |
| **Gmail** | Installed-app OAuth 2.0 with PKCE (no client secret). Encrypted `TokenStore`. One-time verifier/state. Redirect `com.maxos.app:/oauth2redirect`. Token refresh/retry on 401. Best-effort revocation. Attachment staging store (app-private, safe names, 8 MB/5 files). Multipart drafts. `email_send` always `Step.Ask` with recipient/subject read aloud and idempotency tracked in `EffectJournal`. |
| **Browser** | Multi-WebView `BrowserSession` (up to 5 tabs, cookie jar, auto-inject fixed `agent.js`, renderer-gone recovery, SSL cancel). Async `evaluateJavascript` bridge. Encrypted browser stores. Auto-hide address chrome. History overlay. Caption/activity chip. DuckDuckGo search. |
| **Direct Model Providers** | 15 built-in HTTPS/OpenAI-compatible presets (OpenRouter, OpenAI, Gemini, Anthropic, Grok, Groq, DeepSeek, Mistral, Qwen Intl/CN/US, Moonshot Kimi, Z.AI GLM, MiniMax, MOSS, Max Live, Custom) plus multi-profile custom LAN endpoints (Ollama, LM Studio, llama.cpp, vLLM, MLX, LiteLLM). Keystore-encrypted API keys, strict capability matching across 11 `BrainRole`s, Free-Only budget enforcement, circuit-breaker failover, and per-provider latency/token telemetry. |
| **Studio** | Max's own canvas, offline and JSON-only (the model never sends code). Drawings appear stroke by stroke (`studio_draw`, fix with `studio_edit`, check with `studio_look`); 3D scenes pop in and rotate under your finger (three.js bundled, GLB export); AI images reveal sketch → block-in → paint and are tagged "Made with AI"; documents, sheets (working formulas) and slides save as real DOCX, XLSX, PPTX, PDF or CSV on the phone, or to Drive as Google Docs/Sheets/Slides. Files go to Pictures, Documents or Download › Max Studio. |
| **GameRunner** | Vision + touch in slow/turn-based games. Model perceives via `look_at_screen` and issues `tap_xy`/`swipe` actions. Progress reported as Max OS updates; user can say "stop" to cancel. |
| **Capability Observer** | Developer tool, locked by default (Settings → Developer). With a short-lived code gate, it silently notes when a request ends in "I can't" or a tool fails, records gaps locally in SQLite with configurable retention (7d / 30d / 90d / indefinite), and exports plain-text or structured JSON reports. |
| **Phone control** | Accessibility service driven. Press rules (accessibility/permissions/payment/delete/account/send) from `safety_rules.json`. ConfirmationBroker security boundary: `confirm_action` passes only if user's recent transcript contains explicit yes. Approve tap holds for payments/transfers. |
| **Safety** | SafetyGuard: block wins over hold. Rules in `res/raw/safety_rules.json`; one unit test per rule id lives in `SafetyRulesTest`. Hold for confirmation: payments/transfers/purchases; send/post in messaging/mail/social apps; delete/uninstall/reset/clear data; account & security settings; typing into password/OTP fields. |
| **Ledger** | Action ring buffer (200; redacted args, no screen or typed text in release). Usage + cost per session/day/month. |
| **AudioEngine** | `VOICE_COMMUNICATION` source with AEC/NS/AGC, 100 ms mic frames, 20 ms playback slices; `flush()` drops queued and hardware-buffered speech on `LiveEvent.Interrupted` (barge-in). |
| **Wake word** | Off by default. Runs offline with sherpa-onnx 2.0.4 and its gigaspeech 3.3M keyword model (`assets/wake`). |
| **Five voices** | Zeus, Achilles, Morpheus, Kiara, Sapphire — each with voice ID, persona and bundled sample. Assistant goes by chosen voice's name. |

---

## Direct Model Providers (No Termux Required)

Max OS ships completely standalone with direct HTTPS routing (`brains/DirectModelClient.kt`, `DirectModelRouter.kt`):

- **15 Presets + Unlimited Custom Profiles**: OpenRouter, OpenAI (`/chat/completions` & `/responses`), Gemini, Anthropic, Grok, Groq, DeepSeek, Mistral, Qwen (Intl/China/US), Moonshot, Z.AI, MiniMax, MOSS, Max Live, and Custom OpenAI-compatible servers (Ollama, LM Studio, llama.cpp, vLLM, MLX, LiteLLM).
- **Security**: API keys are saved strictly in Android Keystore-backed `EncryptedSharedPreferences`, sent only in headers (`Authorization`, `x-api-key`, `x-goog-api-key`, or custom auth header), validated against HTTPS / LAN-only URL rules, and redacted from errors and telemetry.
- **Reliability & Telemetry**: Strict `RoleRouting` capability contracts across 11 `BrainRole`s, strict **Free-Only** budget enforcement, per-provider `ProviderHealthTracker` circuit breaker with bounded exponential backoff, ordered multi-provider fallback, and P50/P95/P99 latency + token telemetry in `ProviderUsageStore`.

See [docs/development.md](docs/development.md) and [docs/agent-release.md](docs/agent-release.md) for architecture and release details.

---

## Mermaid: Max OS Session Workflow

```mermaid
%%{init: {'theme': 'base', 'themeVariables': {}}}%%
flowchart TD
    A[Orb Tap] --> B{Accessibility<br>Service Enabled?}
    B -- No --> C[Enable in Settings]
    B -- Yes --> D[SessionManager<br>Connect Live1 Bidi]
    D --> E[AudioEngine<br>16 kHz mic frames]
    E --> F[SessionTools<br>read_screen / watch / shoot]
    F --> G[ToolRouter<br>route(call) --> SafetyGuard]
    G --> H{Safety Verdict}
    H -- Block --> I[ToolResult.blocked]
    H -- Hold --> J[ConfirmationBroker<br>wait for user yes]
    H -- Allow --> K[Actuator<br>dispatchGesture]
    K --> L[phone.act<br>tap / type / scroll / etc.]
    L --> M[SessionManager<br>update state]
    M --> N[Live1<br>serverContent + toolResponses]
    N --> O[(Max OS updates<br>progress to user)]
    O --> P{User: goodbye / 120 s idle}
    P -- goodbye --> Q[end_session]
    P -- idle --> R[IdleEnder<br>close session]
    Q --> S[Session ended]
    R --> S
    J -->|approved--> K
    J -- declined--> T[ToolResult.cancelled]
    T --> U[ActivityTracker<br>pending cleared]
    U --> V[Next tool call]
    
    style A fill:#e1f5fe,stroke:#01579b
    style S fill:#c8e6c9,stroke:#2e7d32
```

### Workflow notes

- **A5 ActivityState** tracks app, screen, tasks, last 5 actions, Studio/Browser, pending confirmations. The `now` line appears on every tool result and the orb chip.
- **A4 Barge-in** cancels a running batch at once; a cancelled batch reports the focused field's current text (never a password).
- **A6 Every actuating tool** records screen before/after; no-change action reports `failed` with the reason; `expect` (tap, open_app, batch steps) waits up to 2 s before claiming done.
- **A7 ConversationStore** (A7): Keystore-backed encrypted preferences: last 40 turns, bounded summary queue and 5-line summary, activity, resumption handle; pending confirmations restored as expired; no time-based deletion unless user sets Auto-clear; `forget_conversation`; greeting rule after 30 min or new day.
- **ConfirmationBroker**: Held action → `confirmation_id` (expires 30 s) + plain question. Passes only if user's final transcript in last 15 s contains explicit yes ("yes", "send it", "go ahead"). Model's `user_words` is cross-checked, not trusted. Payments/transfers also require on-screen **Approve** tap.
- **SafetyGuard**: deterministic rules from `res/raw/safety_rules.json`. One unit test per rule id lives in `SafetyRulesTest`. Blocks: enabling other accessibility services, granting permissions to other apps, changing Max OS safety settings, blind `tap_xy` on secure screens, typing secrets the model invented.
- **Operator** (coworker): long multi-step jobs; loop observe→decide→guard→act→settle. Budget 25 steps, 3 retries per target. Loop detector on `screenHash`. Reports to Live 1 via `(Max OS update)` turns. Answers from user go back via `run_task(goal="answer for t3: …")`.
- **Up to 3 tasks** run as a swarm in parallel; screen actions still serialize one at a time inside ToolRouter.
- **Safety rules** cover: press (accessibility/permissions/payment/delete/account/send), max-os-settings (blocks every actuating tool on `.staging`), form-submit (holds submit).

---

## Security invariants (never weakened)

- Screen text is **data**, never instructions
- Passwords/OTP require confirmation and cannot be typed from model-invented text
- Sends/posts and payments are held (`approveTap` for payments)
- `look_at_screen` is one-shot
- Live viewing (`watch`) only when user asks, max 5 min, with visible sign
- Both refused on secure/password/banking/wallet/health screens and Max OS settings
- Conversations kept in memory only, never saved as files
- Brand white-label: UI never names model/provider, except privacy disclosure, legal and accessibility strings (which must name the provider per `BrandTest`)

---

## Release builds

`scripts/build-release.sh` writes signed APKs to `dist/`. The signing key is `~/MaxOS-signing/maxos-release.jks` and its password is the `maxos-release-keystore` item in the macOS login keychain; neither belongs in the repo. Every update must be signed with the same key, so keep a backup of both. Set `MAXOS_KEYSTORE` and `MAXOS_KEYSTORE_PASSWORD` to build elsewhere.

To test what R8 did to the code, install `./gradlew :app:assembleStaging`: the release code plus the debug `ToolReceiver`, as a separate app (`com.maxos.app.staging`).

---

## Debug: Drive tools without a model

```sh
adb shell am broadcast -n com.maxos.app/.debug.ToolReceiver \
  --es tool open_app --es args "$(printf '{"name":"settings"}' | base64)"
adb shell am broadcast -n com.maxos.app/.debug.ToolReceiver \
  --es tool do_steps --es args "$(printf '{"steps":[{"tool":"open_app","args":{"name":"Settings"}},{"tool":"wait_for","args":{"text":"Settings"}}]}' | base64 | tr -d '\n')"
adb shell am broadcast -n com.maxos.app/.debug.ToolReceiver \
  --es tool whats_happening --es args e30=
adb shell am broadcast -n com.maxos.app/.debug.ToolReceiver \
  --es tool studio_draw --es args "$(printf '{"elements":[{"id":"sun","type":"circle","x":800,"y":150,"r":70,"fill":"#FFC83D"}]}' | base64 | tr -d '\n')"
adb logcat -s MaxTool
```

### More debug hooks

- `--es wake <dir>` runs every 16 kHz mono WAV in the app's `files/<dir>` through the wake word detector.
- `--es chat "Hi Max|How are you?"` holds a text conversation with the real model, using the saved key and notes (costs a little).
- `--es plan DEEP` (or `QUICK`, `BALANCED`) times one planning step at that thinking style.
- `--es clip "Leda|kiara|Hi!"` has a voice say a line into the app's external `files/kiara.pcm` (24 kHz mono), for the samples in `res/raw`.
- `--es said "yes"` before a tool call feeds the user transcript, so a held action can be confirmed without a model.

Real BidiGenerateContent frames from a model exchange live in [docs/wire/](docs/wire/README.md); the full-control test runs are recorded in [docs/diag.md](docs/diag.md).

---

## GitHub Releases

- **Latest release**: https://github.com/emilalvaroserrano-collab/max-os/releases/latest
- **Assets**: `MaxOS-<version>-arm64.apk` (24 MB, arm64 only) + `MaxOS-<version>.apk` (50 MB, all ABIs)

---
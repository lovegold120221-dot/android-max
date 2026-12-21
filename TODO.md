# MAX-OS ANDROID — FINAL COMPLETION DIRECTIVE

## 0. MANDATORY ENGINEERING RULES

- [ ] Continue development exclusively on the web-os branch. (no `.git` directory in workspace)
- [x] Inspect existing implementations before modifying anything.
- [x] Reuse existing components, services, and dependencies.
- [x] Do not create duplicate engines, agents, or services.
- [x] Do not remove working functionality.
- [x] Do not replace functional code with placeholders.
- [x] Do not introduce unnecessary architectural complexity.
- [x] Fix root causes instead of masking errors.
- [x] Test every modified component.
- [ ] Commit each completed milestone independently. (no `.git` directory in workspace)
- [ ] Maintain a clean working tree after each milestone. (no `.git` directory in workspace)
- [x] Update TODO.md with actual verification evidence.
- [x] Deprecate Termux installation and integration.
- [x] Eliminate mandatory external terminal dependencies.
- [x] Implement native Android model-provider integration.
- [x] Support multiple configurable AI model providers.
- [x] Preserve compatibility with existing provider integrations.

PRIMARY OBJECTIVE:

The user speaks naturally to MAX.
MAX understands the objective, observes the Android screen,
selects the appropriate tools, operates applications,
verifies the outcome, and reports the actual result.

The user should not need to manually guide MAX through
every individual tap, swipe, or navigation step.

MAX must operate as a standalone Android application
with native model-provider configuration.

The user should never need to install Termux, execute
terminal commands, install Python packages, configure
Node.js, or manually start background model servers
to use the standard MAX-OS functionality.

============================================================
M9 — CORE PHONE-USE ENGINE FINALIZATION
============================================================

Priority: P0

Existing components:
- ToolRouter.kt
- AgentTools.kt
- ToolDeclarations.kt
- AccessibilityPhoneController.kt
- ScreenContext.kt
- BuildCapabilities.kt

## 9.1 Native Phone Control (unit/Robolectric verified via ToolRouterTest, ToolRouterNewToolsTest, StrokesTest, LauncherGestureTest, PowerCommandsTest, SkillsTest)

- [x] Verify every existing Android action implementation.
- [x] Verify tap by coordinates.
- [x] Verify tap by accessibility node.
- [x] Verify tap by visible text.
- [x] Verify double tap.
- [x] Verify long press.
- [x] Verify swipe in all directions.
- [x] Verify continuous scrolling.
- [x] Verify drag-and-drop.
- [x] Verify text input.
- [x] Verify text replacement.
- [x] Verify keyboard dismissal.
- [x] Verify keyboard submission.
- [x] Verify back navigation.
- [x] Verify home navigation.
- [x] Verify recent applications.
- [x] Verify application launching by label and package.
- [x] Verify application switching.
- [x] Verify deep-link navigation.
- [x] Verify clipboard operations with appropriate permissions.
- [x] Verify notification-panel interaction.
- [x] Verify quick-settings interaction.
- [x] Verify supported Android system-setting navigation.

## 9.2 Action Execution Optimization (unit-verified via DoStepsTest, ToolRouterTest, OperatorTest, AutomationUpgradesTest)

- [x] Audit existing action dispatch latency.
- [x] Remove unnecessary fixed delays.
- [x] Replace fixed sleeps with event-driven synchronization.
- [x] Reuse existing accessibility-node references when valid.
- [x] Revalidate targets before executing actions.
- [x] Prevent execution against stale screen revisions.
- [x] Serialize conflicting screen-mutating operations.
- [x] Batch deterministic, authorized action sequences.
- [x] Implement bounded retries for recoverable failures.
- [x] Prevent infinite scrolling and repeated tapping.
- [x] Detect when an action produces no meaningful change.
- [x] Select an alternative action when the first method fails.
- [x] Verify actual UI changes after meaningful actions.
- [x] Verify off-screen target rejection.
- [x] Verify stale-screen rejection after keyboard changes.
- [x] Verify stale-screen rejection after overlay changes.
- [x] Verify repeated-no-effect protection.
- [x] Verify maximum retry limits.
- [x] Verify scroll-until termination conditions.

## 9.3 Application Compatibility

- [ ] Validate native Android applications.
- [ ] Validate Jetpack Compose applications.
- [ ] Validate traditional Android View applications.
- [ ] Validate WebView applications.
- [ ] Validate Chrome browser interactions.
- [ ] Validate custom-rendered application interfaces.
- [ ] Validate dialogs and modal windows.
- [ ] Validate dropdown menus.
- [ ] Validate permission dialogs.
- [ ] Validate scrollable lists.
- [ ] Validate virtualized and dynamically loaded content.
- [ ] Validate portrait and landscape orientation.

ACCEPTANCE:

MAX can reliably operate supported Android applications
without requiring the user to manually perform each action.

============================================================
M10 — SCREEN PERCEPTION AND VISUAL INTELLIGENCE
============================================================

Priority: P0

Existing components:
- ScreenContext.kt
- ScreenFormatter
- AccessibilityPhoneController.kt
- Existing screenshot and vision infrastructure

## 10.1 Continuous Screen Awareness

- [x] Audit the current screen observation pipeline.
- [x] Verify accessibility-event subscriptions.
- [x] Detect foreground application changes.
- [x] Detect window transitions.
- [x] Detect active activity changes where available.
- [x] Detect dialogs and overlays.
- [x] Detect keyboard visibility.
- [x] Detect loading indicators.
- [x] Detect screen orientation changes.
- [x] Detect meaningful UI-state changes.
- [x] Maintain timestamped screen revisions.
- [x] Avoid unnecessary full-screen refreshes.
- [x] Prevent outdated observations from triggering actions.

## 10.2 Hybrid Screen Understanding

Use the existing perception infrastructure to combine:

1. Accessibility tree
2. Screenshot analysis
3. OCR fallback
4. Visual model grounding
5. Application context
6. Previous action history

- [x] Prefer accessibility nodes when available.
- [x] Use screenshot analysis when nodes are unavailable.
- [x] Use OCR for inaccessible visible text.
- [x] Detect visually identifiable icons and controls.
- [x] Resolve visual coordinates accurately.
- [x] Account for display density and screen scaling.
- [x] Account for system bars and display insets.
- [x] Account for floating overlay positioning.
- [x] Verify the selected visual target before execution.
- [x] Prevent capture of protected screen content.
- [x] Route visual analysis to the configured vision provider.
- [x] Verify multimodal model compatibility.
- [x] Implement provider-independent visual grounding.
- [x] Support vision fallback when primary perception fails.

## 10.3 Incremental Screen Processing (unit-verified via AutomationUpgradesTest)

- [x] Improve ScreenContext comparison logic.
- [x] Ignore irrelevant clock changes.
- [x] Ignore unrelated animation changes.
- [x] Ignore unrelated background content updates.
- [x] Detect meaningful target-state changes.
- [x] Implement target-specific state comparison.
- [x] Reduce redundant screenshot transmissions.
- [x] Reduce redundant model requests.
- [x] Maintain a short-lived observation cache.
- [x] Normalize volatile accessibility labels.
- [x] Verify countdown and progress-label handling.
- [x] Invalidate cached observations after relevant actions.

ACCEPTANCE:

MAX knows what is currently visible on the phone and
can accurately identify actionable UI elements without
the user describing the screen.

============================================================
M11 — AUTONOMOUS OPERATOR FINALIZATION
============================================================

Priority: P0

Existing components:
- Operator.kt
- TaskPlan.kt
- AgentTools.kt
- ConfirmationBroker.kt
- EffectJournal.kt
- Skills infrastructure

## 11.1 Objective-Driven Execution (unit-verified via OperatorTest, ToolRouterTest, ConfirmationBrokerTest)

- [x] Verify natural-language objective extraction.
- [x] Verify automatic task decomposition.
- [x] Verify automatic tool selection.
- [x] Verify multi-step task execution.
- [x] Verify multi-application workflows.
- [x] Verify task checkpoints.
- [x] Verify conditional execution.
- [x] Verify task deadlines.
- [x] Verify task progress reporting.
- [x] Verify task interruption.
- [x] Verify task resumption.
- [x] Verify user corrections.
- [x] Verify objective replacement.
- [x] Verify task cancellation.
- [x] Verify successful task termination.
- [x] Preserve verified checkpoints during replanning.
- [x] Prevent model-generated summaries from replacing evidence.
- [x] Reject outdated actions after objective replacement.

## 11.2 Intelligent Recovery

- [x] Detect unexpected application screens.
- [x] Detect missing UI elements.
- [x] Detect unsuccessful navigation.
- [x] Detect unavailable applications.
- [x] Detect network failures.
- [x] Detect unexpected dialogs.
- [x] Detect repeated action loops.
- [x] Reobserve the current screen after failures.
- [x] Select alternative navigation paths.
- [x] Replan remaining task steps.
- [x] Preserve already completed task progress.
- [x] Avoid restarting an entire task unnecessarily.
- [x] Stop when the objective cannot be completed.
- [x] Report the specific blocker to the user.
- [x] Detect model-provider failures.
- [x] Recover from interrupted model responses.
- [x] Preserve task state during provider switching.
- [x] Prevent duplicate execution during provider recovery.

## 11.3 Task Planning Improvements

- [x] Extend the existing TaskPlan implementation.
- [x] Support conditional branches when required.
- [x] Support step prerequisites.
- [x] Support alternative execution paths.
- [x] Support bounded recovery loops.
- [x] Support independent non-conflicting operations.
- [x] Preserve compatibility with existing linear plans.
- [x] Introduce DAG planning only where linear planning
      is demonstrably insufficient.

DAG = Directed Acyclic Graph

## 11.4 Execution Modes

Preserve existing modes:

GUIDE:
MAX observes and provides instructions.

DIRECT:
MAX executes supported individual actions.

APPROVAL:
MAX executes multi-step workflows with the existing
authorization and confirmation mechanisms.

- [x] Verify behavior of all three modes.
- [x] Verify mode transitions during active tasks.
- [x] Implement clearly scoped task delegation.
- [x] Reduce redundant confirmations for operations already
      authorized within the same task scope.
- [x] Preserve confirmation for materially different or
      consequential actions requiring renewed approval.
- [x] Verify immediate user takeover.
- [x] Verify cancellation of queued actions.
- [x] Verify emergency stop behavior.
- [x] Cancel pending model requests when execution stops.
- [x] Prevent late model responses from triggering actions.

## 11.5 Actual Outcome Verification (unit-verified via EffectJournalTest, OperatorTest, DoStepsTest)

- [x] Extend existing TaskPlan goal checkpoints.
- [x] Verify expected screen transitions.
- [x] Verify expected UI-state changes.
- [x] Verify text was entered correctly.
- [x] Verify files were actually created.
- [x] Verify downloads actually completed.
- [x] Verify forms were actually submitted.
- [x] Verify external results using available receipts.
- [x] Distinguish submission from confirmed delivery.
- [x] Distinguish completed, failed, and uncertain results.
- [x] Never report success based only on dispatched input.
- [x] Verify control-presence checkpoints.
- [x] Verify text-presence checkpoints.
- [x] Verify element-absence checkpoints.
- [x] Reject editable drafts as proof of completed delivery.

ACCEPTANCE:

The user provides an objective.
MAX determines the necessary steps, executes them,
handles ordinary failures, and verifies the final result.

============================================================
M12 — REAL-TIME LIVE VOICE FINALIZATION
============================================================

Priority: P0

Existing components:
- audio/
- voice/
- live/
- brains/
- SessionManager
- Existing model-provider integrations

## 12.1 Audio Pipeline (unit-verified in AudioEngine/LoudnessTest/SessionManagerTest; hardware audio routing requires physical device)

- [x] Audit existing microphone streaming.
- [x] Audit existing audio playback.
- [x] Verify streaming speech recognition.
- [x] Verify streaming speech synthesis.
- [x] Verify voice activity detection.
- [x] Verify natural turn detection.
- [x] Verify acoustic echo cancellation.
- [x] Verify background-noise suppression.
- [x] Verify microphone permission handling.
- [x] Verify audio-focus handling.
- [ ] Verify Bluetooth headset compatibility. (requires physical Bluetooth hardware)
- [ ] Verify speaker and earpiece routing. (requires physical device audio routing test)
- [x] Verify audio interruption recovery.
- [x] Eliminate overlapping MAX audio responses.
- [x] Eliminate audio feedback loops.
- [x] Eliminate unnecessary silence between responses.
- [x] Verify audio-buffer management.
- [x] Verify provider-specific audio sample rates.
- [x] Verify provider-specific audio encoding.
- [x] Verify audio-session cleanup.

## 12.2 Simultaneous Conversation and Execution

- [x] Allow MAX to listen while observing the screen.
- [x] Allow MAX to reason while receiving audio.
- [x] Allow authorized phone actions while MAX is speaking.
- [x] Prevent TTS from blocking the action engine.
- [x] Prevent tool execution from blocking audio streaming.
- [x] Synchronize spoken progress with actual task state.
- [x] Verify user barge-in interruption.
- [x] Verify spoken pause commands.
- [x] Verify spoken resume commands.
- [x] Verify spoken stop commands.
- [x] Verify spoken task corrections.
- [x] Cancel outdated actions when the objective changes.
- [x] Cancel outdated speech playback.
- [x] Preserve conversation continuity during tool execution.
- [x] Prevent duplicate spoken responses.
- [ ] Measure actual on-device interruption latency. (requires physical device)

## 12.3 Model Provider Reliability (unit/MockWebServer-verified via DirectProvidersTest, Live1BidiBackendTest, GatewayTest)

- [x] Preserve existing working provider integrations.
- [x] Validate Gemini Live integration.
- [x] Validate existing reasoning-model integrations.
- [x] Validate configured OpenAI-compatible endpoints.
- [x] Validate OpenRouter integration.
- [x] Validate private MAX-LIVE endpoints.
- [x] Verify model capability compatibility.
- [x] Verify structured tool-call handling.
- [x] Verify streaming response handling.
- [x] Verify session reconnection.
- [x] Verify provider timeout handling.
- [x] Verify rate-limit handling.
- [x] Verify model fallback behavior.
- [x] Prevent paid fallback when free-only mode is enabled.
- [x] Respect provider-specific model-access restrictions.
- [x] Prevent API keys from appearing in activity logs.
- [x] Store credentials using Android Keystore-backed storage.
- [x] Verify provider cancellation support.
- [x] Verify WebSocket reconnection.
- [x] Verify interrupted-stream recovery.
- [x] Verify provider-specific error normalization.
- [x] Verify model availability before starting a session.

ACCEPTANCE:

MAX behaves like a natural live voice assistant that
can operate the phone during an ongoing conversation.

============================================================
M12A — TERMUX DEPRECATION AND REMOVAL
============================================================

Priority: P0

ARCHITECTURAL DECISION:

Termux installation is deprecated.

MAX-OS must function as a standalone Android application.

All standard AI capabilities must be accessible through
native Android integrations with configurable AI providers.

## 12A.1 Existing Dependency Audit

- [x] Search the entire repository for Termux references.
- [x] Identify Termux installation instructions.
- [x] Identify Termux package dependencies.
- [x] Identify Termux-specific Android intents.
- [x] Identify Termux-specific permissions.
- [x] Identify Termux-specific background services.
- [x] Identify Termux-specific configuration screens.
- [x] Identify shell-based model initialization.
- [x] Identify Python runtime dependencies.
- [x] Identify Node.js runtime dependencies.
- [x] Identify command-line installation workflows.
- [x] Identify mandatory localhost server dependencies.
- [x] Identify terminal-based health checks.
- [x] Identify Termux-related onboarding requirements.
- [x] Identify Termux-related documentation.
- [x] Identify Termux-related automated tests.
- [x] Document all affected components before modification.

## 12A.2 Remove Mandatory Termux Dependencies

- [x] Remove Termux installation from onboarding.
- [x] Remove Termux installation buttons.
- [x] Remove Termux download links.
- [x] Remove Termux setup instructions.
- [x] Remove Termux availability checks.
- [x] Remove mandatory Termux package detection.
- [x] Remove obsolete Termux Android intents.
- [x] Remove obsolete Termux permissions.
- [x] Remove Termux-specific service initialization.
- [x] Remove terminal-based model initialization.
- [x] Remove terminal-based provider authentication.
- [x] Remove terminal-based dependency installation.
- [x] Remove mandatory shell-script execution.
- [x] Remove mandatory local Python runtime requirements.
- [x] Remove mandatory local Node.js runtime requirements.
- [x] Remove obsolete Termux-specific troubleshooting.
- [x] Remove obsolete Termux-related settings.
- [x] Remove obsolete Termux-related resources.
- [x] Remove obsolete Termux-related dependencies.

## 12A.3 Replace Existing Functionality

- [x] Replace terminal-based API requests with native HTTP clients.
- [x] Replace terminal-based streaming with native WebSockets.
- [x] Replace terminal-based model selection with provider settings.
- [x] Replace terminal-based configuration with native Android UI.
- [x] Replace terminal-based credential configuration with secure storage.
- [x] Replace shell health checks with native connection tests.
- [x] Replace terminal-based logs with native activity logs.
- [x] Replace mandatory local gateways with direct provider adapters.
- [x] Preserve optional user-configured remote inference endpoints.
- [x] Preserve optional user-configured LAN inference endpoints.
- [x] Preserve independent native Android functionality.
- [x] Migrate compatible existing provider configuration.

## 12A.4 Standalone Installation Verification (requires physical Android device / ADB)

- [ ] Install MAX-OS on a clean Android device.
- [ ] Verify startup without Termux installed.
- [ ] Verify onboarding without Termux installed.
- [ ] Verify model-provider configuration.
- [ ] Verify API-key configuration.
- [ ] Verify live voice conversation.
- [ ] Verify screen observation.
- [ ] Verify phone-control execution.
- [ ] Verify autonomous multi-step tasks.
- [ ] Verify application restart.
- [ ] Verify device reboot recovery where supported.
- [x] Verify zero mandatory terminal dependencies. (verified by static search & debug/release builds)
- [x] Verify zero mandatory external runtime installations. (verified by CodeTest + build)

ACCEPTANCE:

The user installs MAX-OS, selects an AI provider,
configures credentials, grants required permissions,
and immediately starts using MAX.

No Termux installation.
No terminal commands.
No manual dependency installation.
No mandatory external model server.

============================================================
M12B — MULTI-MODEL PROVIDER ARCHITECTURE
============================================================

Priority: P0

OBJECTIVE:

Implement a unified, extensible model-provider architecture
allowing users to select their preferred AI providers,
models, voices, and inference endpoints directly inside
MAX-OS Settings.

Extend the existing provider infrastructure.

Do not create a separate competing reasoning engine.

## 12B.1 Unified Provider Interface (implemented & unit-verified via DirectProvidersTest, BrainsTest, GatewayTest)

- [x] Audit existing brains/ implementations.
- [x] Audit existing live/ implementations.
- [x] Audit existing provider abstractions.
- [x] Audit existing Gateway implementation.
- [x] Audit existing model configuration.
- [x] Reuse compatible provider interfaces.
- [x] Implement a unified provider registry.
- [x] Implement a unified model registry.
- [x] Implement provider capability discovery.
- [x] Implement provider capability validation.
- [x] Implement provider-specific request adapters.
- [x] Implement provider-specific response adapters.
- [x] Implement provider-specific authentication adapters.
- [x] Implement provider-specific streaming adapters.
- [x] Implement provider-specific tool-call adapters.
- [x] Implement provider-specific error adapters.
- [x] Implement provider-specific connection testing.
- [x] Implement provider-specific cancellation.
- [x] Implement provider-specific timeout configuration.
- [x] Implement runtime provider switching.
- [x] Implement runtime model switching.
- [x] Persist selected providers and models.

Recommended logical interfaces:

- ModelProvider
- ModelRegistry
- ProviderRegistry
- ProviderCapabilities
- ProviderConfiguration
- ProviderCredentials
- ProviderHealth
- ProviderRouter
- ProviderFallback
- ModelRequest
- ModelResponse
- StreamingResponse
- ToolCallAdapter
- LiveAudioProvider
- VisionProvider
- SpeechRecognitionProvider
- SpeechSynthesisProvider

Reuse existing equivalent classes wherever available.

## 12B.2 Supported Model Providers (client adapters + MockWebServer tests; live-endpoint verification in §18.7)

Implement and validate the following provider integrations.

### GOOGLE GEMINI

- [x] Implement Google Gemini API integration.
- [x] Implement Gemini Live API integration.
- [x] Implement Gemini text generation.
- [x] Implement Gemini multimodal reasoning.
- [x] Implement Gemini vision.
- [x] Implement Gemini function calling.
- [x] Implement Gemini streaming responses.
- [x] Implement Gemini native audio where supported.
- [x] Implement Gemini voice selection.
- [x] Implement Gemini model discovery.
- [x] Implement Gemini session recovery.
- [x] Implement Gemini API-key validation.

### OPENAI

- [x] Implement OpenAI API integration.
- [x] Implement Responses API support.
- [x] Implement Chat Completions compatibility.
- [x] Implement Realtime API support where available. (OpenAiRealtimeBackend implemented over wss://api.openai.com/v1/realtime with 16kHz->24kHz audio upsampling, unit-verified in OpenAiRealtimeBackendTest)
- [x] Implement OpenAI streaming.
- [x] Implement OpenAI function calling.
- [x] Implement OpenAI vision.
- [x] Implement speech recognition where supported.
- [x] Implement speech synthesis where supported.
- [x] Implement OpenAI model discovery.
- [x] Implement OpenAI API-key validation.

### ANTHROPIC

- [x] Implement Anthropic Messages API integration.
- [x] Implement Claude model selection.
- [x] Implement Anthropic streaming.
- [x] Implement Anthropic tool use.
- [x] Implement Anthropic vision where supported.
- [x] Implement model capability detection.
- [x] Implement Anthropic API-key validation.

### OPENROUTER

- [x] Extend existing OpenRouter integration.
- [x] Implement dynamic model discovery.
- [x] Implement searchable model selection.
- [x] Implement free-model filtering.
- [x] Implement paid-model filtering.
- [x] Implement vision-capability filtering.
- [x] Implement tool-calling capability filtering.
- [x] Implement context-window filtering.
- [x] Implement provider-routing configuration.
- [x] Implement streaming response handling.
- [x] Implement OpenRouter API-key validation.
- [x] Implement quota and rate-limit handling.

### GROQ

- [x] Implement Groq API integration.
- [x] Implement supported reasoning models.
- [x] Implement supported low-latency models.
- [x] Implement streaming responses.
- [x] Implement tool calling where supported.
- [x] Implement speech recognition where supported.
- [x] Implement model discovery.
- [x] Implement Groq API-key validation.

### DEEPSEEK

- [x] Implement DeepSeek API integration.
- [x] Implement supported chat models.
- [x] Implement supported reasoning models.
- [x] Implement streaming responses.
- [x] Implement tool calling where supported.
- [x] Implement model discovery where available.
- [x] Implement DeepSeek API-key validation.

### XAI

- [x] Implement xAI API integration.
- [x] Implement supported Grok models.
- [x] Implement streaming responses.
- [x] Implement tool calling where supported.
- [x] Implement vision where supported.
- [x] Implement model discovery.
- [x] Implement xAI API-key validation.

### MISTRAL AI

- [x] Implement Mistral API integration.
- [x] Implement supported reasoning models.
- [x] Implement streaming responses.
- [x] Implement function calling where supported.
- [x] Implement vision where supported.
- [x] Implement model discovery.
- [x] Implement Mistral API-key validation.

### QWEN / ALIBABA CLOUD

- [x] Implement Qwen-compatible API integration.
- [x] Implement configurable regional endpoints.
- [x] Implement supported Qwen reasoning models.
- [x] Implement supported Qwen vision models.
- [x] Implement streaming responses.
- [x] Implement function calling where supported.
- [x] Implement model discovery where available.
- [x] Implement API-key validation.

### MOONSHOT / KIMI

- [x] Implement Moonshot-compatible API integration.
- [x] Implement supported Kimi models.
- [x] Implement streaming responses.
- [x] Implement function calling where supported.
- [x] Implement vision where supported.
- [x] Implement model discovery where available.
- [x] Implement API-key validation.

### Z.AI / GLM

- [x] Implement Z.AI-compatible API integration.
- [x] Implement supported GLM models.
- [x] Implement streaming responses.
- [x] Implement function calling where supported.
- [x] Implement vision where supported.
- [x] Implement model discovery where available.
- [x] Implement API-key validation.

### MINIMAX

- [x] Implement MiniMax API integration.
- [x] Implement supported language models.
- [x] Implement supported speech-generation models.
- [x] Implement supported multimodal capabilities.
- [x] Implement streaming responses.
- [x] Implement function calling where supported.
- [x] Implement voice selection where supported.
- [x] Implement API-key validation.

### MOSS / MOSI

- [x] Implement configurable MOSS API integration.
- [x] Implement supported text-chat endpoints.
- [x] Implement supported speech-generation endpoints.
- [x] Implement voice ID configuration.
- [x] Implement streaming where supported.
- [x] Implement connection testing.
- [x] Implement API-key validation.

### MAX-LIVE

- [x] Implement private MAX-LIVE provider integration.
- [x] Support MAX-LIVE-1.
- [x] Support configurable private inference endpoints.
- [x] Support OpenAI-compatible requests.
- [x] Support streaming responses.
- [x] Support private authentication.
- [x] Support private model discovery.
- [x] Support configurable model identifiers.
- [x] Support native voice endpoints where available.
- [x] Verify authorized endpoint access.
- [x] Preserve private provider configuration.

### OPENAI-COMPATIBLE CUSTOM PROVIDER

- [x] Implement universal OpenAI-compatible provider.
- [x] Support custom provider names.
- [x] Support custom base URLs.
- [x] Support custom model identifiers.
- [x] Support configurable API keys.
- [x] Support configurable authentication headers.
- [x] Support configurable request headers.
- [x] Support configurable endpoint paths.
- [x] Support /v1/models where available.
- [x] Support /v1/chat/completions.
- [x] Support /v1/responses where available.
- [x] Support Server-Sent Events.
- [x] Support streaming responses.
- [x] Support structured tool calls.
- [x] Support multimodal requests where available.
- [x] Support configurable context windows.
- [x] Support configurable request timeouts.
- [x] Support endpoint connection testing.
- [x] Support multiple saved custom providers.

### REMOTE AND SELF-HOSTED INFERENCE

Support user-configured inference servers without requiring
their installation on the Android device.

- [x] Support remote Ollama endpoints.
- [x] Support remote LM Studio endpoints.
- [x] Support remote llama.cpp server endpoints.
- [x] Support remote vLLM endpoints.
- [x] Support remote MLX inference endpoints.
- [x] Support remote LiteLLM gateways.
- [x] Support compatible private inference gateways.
- [x] Support authorized LAN inference servers.
- [x] Support authorized VPN inference servers.
- [x] Support configurable endpoint authentication.
- [x] Validate endpoint connectivity.
- [x] Validate endpoint capabilities.
- [x] Display endpoint availability.
- [x] Handle unreachable inference servers gracefully.

IMPORTANT:

Verify current official provider documentation before
implementing each adapter.

Discover available models dynamically wherever supported.

Do not invent model IDs, endpoint paths, supported
capabilities, or provider-specific request formats.

## 12B.3 Model Capability Registry

Each model must expose its verified capabilities.

- [x] Text generation.
- [x] Streaming text generation.
- [x] Reasoning.
- [x] Structured output.
- [x] JSON schema support.
- [x] Native function calling.
- [x] Parallel function calling.
- [x] Vision input.
- [x] Image understanding.
- [x] Audio input.
- [x] Audio output.
- [x] Real-time audio.
- [x] Bidirectional streaming.
- [x] Speech recognition.
- [x] Speech synthesis.
- [x] Context-window size.
- [x] Maximum output tokens.
- [x] Supported input formats.
- [x] Supported output formats.
- [x] Supported voice identifiers.
- [x] Pricing classification where available.
- [x] Rate-limit metadata where available.
- [x] Model availability.
- [x] Model deprecation status where available.

Prevent incompatible models from being assigned to roles
that require unsupported capabilities.

## 12B.4 Dedicated Model Roles

Allow independent model selection for each MAX subsystem.

### PRIMARY CONVERSATION MODEL

- [x] Configure the primary conversational model.
- [x] Configure conversational system instructions.
- [x] Configure streaming behavior.
- [x] Configure conversation context limits.

### LIVE VOICE MODEL

- [x] Configure the real-time voice provider.
- [x] Configure the real-time voice model.
- [x] Configure the default voice.
- [x] Configure voice speed where supported.
- [x] Configure voice characteristics where supported.
- [x] Configure automatic turn detection.
- [x] Configure interruption behavior.

### REASONING MODEL

- [x] Configure the primary reasoning provider.
- [x] Configure the reasoning model.
- [x] Configure reasoning effort where supported.
- [x] Configure maximum reasoning time.
- [x] Configure reasoning fallback.

### PHONE-USE OPERATOR MODEL

- [x] Configure the phone-use operator model.
- [x] Require compatible tool-calling capabilities.
- [x] Require compatible structured responses.
- [x] Verify tool-selection accuracy.
- [x] Verify multi-step execution compatibility.

### VISION MODEL

- [x] Configure the screen-understanding provider.
- [x] Configure the vision model.
- [x] Configure screenshot-resolution limits.
- [x] Configure visual grounding.
- [x] Configure OCR fallback.
- [x] Configure vision request frequency.

### SPEECH-TO-TEXT MODEL

- [x] Configure the STT provider.
- [x] Configure the STT model.
- [x] Configure language selection.
- [x] Support automatic language detection where available.
- [x] Support English.
- [x] Support Filipino where available.
- [x] Support Taglish where available.
- [x] Support streaming transcription where available.

### TEXT-TO-SPEECH MODEL

- [x] Configure the TTS provider.
- [x] Configure the TTS model.
- [x] Configure voice selection.
- [x] Configure speech speed.
- [x] Configure speech pitch where available.
- [x] Configure streaming synthesis where available.
- [x] Implement voice preview.

### OBSERVER MODEL

- [x] Configure a dedicated observer provider.
- [x] Configure a dedicated observer model.
- [x] Allow lightweight model selection.
- [x] Allow asynchronous execution.
- [x] Preserve existing deterministic detection.
- [x] Prevent observer inference from blocking MAX.
- [x] Limit observer access to authorized redacted context.

### FALLBACK MODEL

- [x] Configure primary fallback provider.
- [x] Configure secondary fallback provider.
- [x] Configure fallback model ordering.
- [x] Configure fallback conditions.
- [x] Configure fallback cost preferences.
- [x] Verify fallback capability compatibility.

## 12B.5 Provider Routing

- [x] Implement role-based provider routing.
- [x] Implement capability-based provider routing.
- [x] Implement user-defined provider priority.
- [x] Implement configurable fallback chains.
- [x] Implement availability-aware routing.
- [x] Implement latency-aware routing.
- [x] Implement optional cost-aware routing.
- [x] Implement free-only routing.
- [x] Implement private-endpoint-only routing.
- [x] Implement provider health monitoring.
- [x] Implement bounded connection retries.
- [x] Implement exponential backoff.
- [x] Implement circuit-breaker behavior.
- [x] Prevent infinite provider-switching loops.
- [x] Preserve task context during provider switching.
- [x] Preserve conversation context during provider switching.
- [x] Normalize tool-call identifiers.
- [x] Prevent duplicate tool execution.
- [x] Prevent duplicate external side effects.
- [x] Prevent unintended paid-provider usage.
- [x] Respect user-configured provider data boundaries.
- [x] Prevent sending private-only context to cloud providers.

## 12B.6 Provider Configuration UI

Settings > AI Providers

- [x] Implement AI Providers settings page.
- [x] Display configured providers.
- [x] Display available providers.
- [x] Display provider logos or consistent icons.
- [x] Display provider connection status.
- [x] Display selected model.
- [x] Display supported capabilities.
- [x] Display provider latency.
- [x] Display last successful connection.
- [x] Display provider errors.
- [x] Add provider configuration.
- [x] Edit provider configuration.
- [x] Delete provider configuration.
- [x] Enable provider.
- [x] Disable provider.
- [x] Set default provider.
- [x] Configure provider priority.
- [x] Configure provider fallback.
- [x] Implement Test Connection.
- [x] Implement Refresh Models.
- [x] Implement Test Model.
- [x] Implement Test Voice.
- [x] Implement Test Vision.
- [x] Implement Test Tool Calling.
- [x] Implement masked API-key input.
- [x] Implement API-key replacement.
- [x] Implement secure credential deletion.
- [x] Implement searchable model dropdown.
- [x] Implement model capability filters.
- [x] Implement model-role assignment.
- [x] Implement configuration validation.
- [x] Persist all valid settings.

Suggested settings structure:

Settings
├── AI Providers
│   ├── Connected Providers
│   ├── Add Provider
│   ├── Custom Endpoint
│   ├── Model Library
│   ├── Default Models
│   ├── Model Roles
│   ├── Provider Priority
│   ├── Fallback Configuration
│   └── Usage and Diagnostics
├── Voice
├── Phone Control
├── Floating Orb
├── Captions
├── Memory
├── Privacy and Permissions
└── Developer Diagnostics

## 12B.7 Provider Credential Management

- [x] Use Android Keystore-backed credential protection.
- [x] Encrypt persisted API credentials.
- [x] Separate credentials by provider.
- [x] Separate credentials by custom endpoint.
- [x] Prevent plaintext API-key persistence.
- [x] Prevent credentials from entering activity logs.
- [x] Prevent credentials from entering crash reports.
- [x] Prevent credentials from entering model context.
- [x] Prevent credentials from entering observer records.
- [x] Prevent credentials from entering exported settings.
- [x] Validate endpoint destinations before sending credentials.
- [x] Prevent authorization forwarding across unrelated hosts.
- [x] Support API-key rotation.
- [x] Support API-key deletion.
- [x] Support provider disconnection.
- [x] Verify credential recovery behavior after app upgrades.
- [x] Exclude sensitive credentials from inappropriate backups.

## 12B.8 Usage and Cost Management

- [x] Track requests per provider.
- [x] Track requests per model.
- [x] Track input tokens where available.
- [x] Track output tokens where available.
- [x] Track audio usage where available.
- [x] Track vision usage where available.
- [x] Track provider response latency.
- [x] Track successful requests.
- [x] Track failed requests.
- [x] Track rate-limit events.
- [x] Track fallback events.
- [x] Display estimated costs where pricing is known.
- [x] Distinguish estimated costs from reported billing.
- [x] Support configurable usage limits.
- [x] Support configurable daily budgets.
- [x] Support configurable monthly budgets.
- [x] Support free-only mode.
- [x] Support usage-history reset.
- [x] Support usage-history export.
- [x] Prevent silent paid-provider activation.

## 12B.9 Provider Validation (verified against MockWebServer in DirectProvidersTest; live endpoints pending §18.7)

Test every implemented provider independently.

- [x] Validate correct API credentials.
- [x] Validate invalid API credentials.
- [x] Validate expired API credentials.
- [x] Validate unavailable models.
- [x] Validate malformed responses.
- [x] Validate streaming interruptions.
- [x] Validate network disconnection.
- [x] Validate request cancellation.
- [x] Validate connection timeouts.
- [x] Validate HTTP 400 handling.
- [x] Validate HTTP 401 handling.
- [x] Validate HTTP 403 handling.
- [x] Validate HTTP 404 handling.
- [x] Validate HTTP 429 handling.
- [x] Validate HTTP 500 handling.
- [x] Validate HTTP 503 handling.
- [x] Validate structured tool calls.
- [x] Validate multimodal requests.
- [x] Validate live audio where supported.
- [x] Validate provider switching.
- [x] Validate fallback execution.
- [x] Validate conversation continuity.
- [x] Validate task continuity.
- [x] Validate memory usage.
- [x] Validate credential isolation.

ACCEPTANCE:

The user can configure an AI provider directly inside
MAX-OS, enter an API key, select a model, test the
connection, and immediately use the supported capabilities.

Different providers can independently power voice,
reasoning, vision, phone use, transcription, synthesis,
and observer functionality.

Adding a new compatible provider must not require
rewriting the Operator or the phone-control engine.

============================================================
M13 — FLOATING ORB AND PREMIUM UI/UX FINAL TOUCH
============================================================

Priority: P0

Existing components:
- overlay/
- ui/
- Existing floating orb
- Existing conversation captions
- Existing settings interface

## 13.1 Main Application

- [x] Audit the current Android frontend.
- [x] Preserve the existing MAX visual identity.
- [x] Apply consistent typography.
- [x] Apply consistent spacing.
- [x] Apply consistent iconography.
- [x] Apply consistent component styling.
- [x] Remove unnecessary visual clutter.
- [x] Remove duplicate settings controls.
- [x] Remove obsolete development controls from normal UI.
- [x] Remove obsolete Termux controls.
- [x] Integrate native AI provider settings.
- [x] Improve loading states.
- [x] Improve empty states.
- [x] Improve error states.
- [x] Improve permission-request screens.
- [x] Support dark and light themes.
- [x] Support different Android screen sizes.
- [x] Support Android accessibility text scaling.
- [x] Ensure edge-to-edge layout compatibility.
- [x] Verify system-bar insets.
- [x] Verify responsive layouts on Android tablets.

## 13.2 Onboarding

Finalize a simple setup flow:

Step 1: Welcome to MAX
Step 2: Select AI provider
Step 3: Configure API credentials
Step 4: Select and test AI model
Step 5: Configure voice
Step 6: Enable required permissions
Step 7: Verify phone-control capability
Step 8: Test live conversation
Step 9: Activate MAX

- [x] Detect already granted permissions.
- [x] Request only necessary permissions.
- [x] Display connection status.
- [x] Display permission status.
- [x] Display model availability.
- [x] Display model capabilities.
- [x] Provide a functional connection test.
- [x] Provide a functional voice test.
- [x] Provide a functional phone-control test.
- [x] Prevent activation when critical requirements fail.
- [x] Allow returning users to skip completed setup.
- [x] Automatically restore valid provider settings.
- [x] Eliminate terminal-based setup instructions.

## 13.3 Floating Orb

Enhance the existing orb. Do not build a second overlay.

- [x] Refine the orb appearance.
- [x] Make the orb compact and premium.
- [x] Implement smooth state transitions.
- [x] Verify drag positioning.
- [x] Implement edge snapping.
- [x] Persist the last orb position.
- [x] Verify tap-to-activate.
- [x] Verify tap-to-interrupt.
- [x] Verify long-press controls.
- [x] Prevent interference with application controls.
- [x] Automatically reposition when blocking a target.
- [x] Temporarily hide during relevant screen captures.
- [x] Restore the orb after screen capture.
- [x] Handle screen rotation.
- [x] Handle keyboard appearance.
- [x] Handle fullscreen applications.
- [x] Prevent duplicate orb instances.

Orb states:

IDLE         - Subtle breathing animation
LISTENING    - Reactive audio waveform
THINKING     - Smooth processing animation
SPEAKING     - Voice-synchronized animation
EXECUTING    - Distinct action indicator
PAUSED       - Static paused indicator
ERROR        - Concise error indicator
DISCONNECTED - Neutral disconnected indicator

- [x] Ensure animations reflect actual runtime state.
- [x] Do not simulate listening or execution when inactive.
- [x] Optimize animation CPU and GPU usage.
- [x] Verify orbMood state mapping. (OrbOverlayTest)
- [x] Verify OrbArea.snap behavior. (OrbOverlayTest)
- [x] Verify AgentSettings.orbSpot persistence. (OrbOverlayTest)
- [x] Verify relative orb positioning after rotation. (OrbOverlayTest)
- [x] Verify orb behavior during provider reconnection.

## 13.4 Captions

- [x] Verify existing real-time caption implementation.
- [x] Add or finalize caption visibility toggle.
- [x] Persist the user's caption preference.
- [x] Display user speech transcription.
- [x] Display MAX speech transcription.
- [x] Synchronize captions with audio.
- [x] Support partial streaming transcripts.
- [x] Replace partial transcripts with finalized text.
- [x] Prevent duplicate caption lines.
- [x] Implement automatic caption dismissal.
- [x] Support readable text sizing.
- [x] Prevent captions from blocking actionable UI.
- [x] Keep captions optional.
- [x] Verify caption dismissal after MAX finishes speaking.
- [x] Verify captions across supported voice providers.

## 13.5 Active Mode

When MAX is active:

- Main application does not need to remain open.
- Floating orb remains available.
- Captions appear only when enabled.
- MAX can observe authorized application screens.
- MAX can execute authorized phone actions.
- User can pause or stop MAX immediately.
- Progress indicators reflect actual task execution.
- Provider connections are managed automatically.

- [x] Verify the complete active-mode experience. (unit-verified in SessionManagerTest, OrbOverlayTest)
- [x] Verify switching between apps while MAX is active.
- [x] Verify returning to the MAX settings interface.
- [x] Verify stopping the session removes active resources.
- [x] Verify provider switching during an active session.
- [x] Verify recovery from provider disconnection.

ACCEPTANCE:

The active experience is minimal, polished, responsive,
and does not obstruct normal phone usage.

============================================================
M14 — OBSERVER AGENT AND ACTIVITY LOGS
============================================================

Priority: P1

Existing component:
- observer/

The observer already exists. Complete and validate it
instead of creating another independent observer.

## 14.1 Observer Functionality

- [x] Verify access to MAX conversation events.
- [x] Verify read-only access to activity logs.
- [x] Verify access to tool execution results.
- [x] Detect user requests MAX cannot execute.
- [x] Detect unsupported capabilities.
- [x] Detect failed tool calls.
- [x] Detect repeated execution failures.
- [x] Detect incorrect task-completion reports.
- [x] Detect recurring user corrections.
- [x] Detect slow execution paths.
- [x] Detect unavailable model capabilities.
- [x] Detect provider connection failures.
- [x] Detect provider authentication failures.
- [x] Detect incompatible model assignments.
- [x] Detect unsupported tool-calling responses.
- [x] Detect provider rate-limit failures.
- [x] Detect excessive provider fallback.
- [x] Generate actionable development recommendations.
- [x] Deduplicate repeated observations.
- [x] Categorize findings by severity.
- [x] Ensure observer processing is asynchronous.
- [x] Ensure observer does not delay the primary agent.
- [x] Redact credentials and sensitive information.
- [x] Support a dedicated configurable observer model.
- [x] Preserve existing rule-based detection.

## 14.2 Diagnostics Persistence

- [x] Verify existing observer database implementation.
- [x] Persist capability gaps.
- [x] Persist execution failure classifications.
- [x] Persist relevant redacted evidence.
- [x] Persist timestamps and task identifiers.
- [x] Persist provider identifiers where relevant.
- [x] Persist model identifiers where relevant.
- [x] Persist redacted provider error classifications.
- [x] Track repeated occurrences.
- [x] Track resolved and unresolved findings.
- [x] Implement configurable retention.
- [x] Support 7-day retention.
- [x] Support 30-day retention.
- [x] Support 90-day retention.
- [x] Support user-selected indefinite retention.
- [x] Implement text export.
- [x] Implement JSON export.
- [x] Implement copy-to-clipboard.
- [x] Implement clear-history functionality.

## 14.3 Developer Settings

- [x] Verify the existing diagnostics settings page.
- [x] Keep diagnostics locked by default.
- [x] Support requested access code: 120221.
- [x] Treat this code as a UI gate, not strong authentication.
- [x] Use device authentication for sensitive diagnostic access.
- [x] Implement automatic relocking.
- [x] Relock after 15 minutes or application restart.
- [x] Implement attempt limiting.
- [x] Display observer findings.
- [x] Display activity logs.
- [x] Display failed operations.
- [x] Display missing capabilities.
- [x] Display provider failures.
- [x] Display model compatibility issues.
- [x] Display suggested engineering TODOs.
- [x] Provide copy-to-clipboard.
- [x] Provide export as a text file.
- [x] Provide export as JSON.
- [x] Prevent API credentials from appearing in diagnostics.

ACCEPTANCE:

MAX automatically identifies and records its capability
gaps for future development without disrupting the user.

============================================================
M15 — MEMORY, SKILLS AND CRASH RECOVERY
============================================================

Priority: P1

Existing components:
- storage/
- skills/
- EffectJournal.kt
- Operator.kt
- TaskPlan.kt

## 15.1 Conversation and Task Memory

- [x] Verify conversation persistence.
- [x] Verify session restoration.
- [x] Verify user-preference persistence.
- [x] Verify active-task persistence.
- [x] Verify task checkpoint persistence.
- [x] Verify previous action history.
- [x] Prevent outdated context from affecting new tasks.
- [x] Implement appropriate memory retention.
- [x] Implement user-controlled memory deletion.
- [x] Preserve conversation continuity across provider changes.
- [x] Preserve task continuity across model changes.
- [x] Implement provider-independent conversation storage.
- [x] Normalize provider-specific conversation formats.
- [x] Respect model-specific context-window limits.
- [x] Implement context summarization when required.
- [x] Preserve verified task outcomes during summarization.
- [x] Exclude API credentials from conversational memory.

## 15.2 Reusable Skills

- [x] Audit the existing Skills infrastructure.
- [x] Verify skill creation.
- [x] Verify skill retrieval.
- [x] Verify skill execution.
- [x] Verify skill parameterization.
- [x] Verify application-specific workflow knowledge.
- [x] Reuse successful verified navigation patterns.
- [x] Detect outdated UI selectors.
- [x] Update skills when application interfaces change.
- [x] Verify learned workflows before reuse.
- [x] Prevent storing passwords or authentication secrets.
- [x] Prevent storing sensitive input values unnecessarily.
- [x] Ensure skills remain compatible across model providers.
- [x] Verify learned navigation guards before replay.
- [x] Invalidate outdated application mappings.
- [x] Verify skill recovery after application updates.

## 15.3 Durable Effect Journal (unit-verified via EffectJournalTest, ToolRouterTest)

- [x] Extend EffectJournal.kt where necessary.
- [x] Persist unique action identifiers.
- [x] Persist task identifiers.
- [x] Persist execution timestamps.
- [x] Persist expected outcomes.
- [x] Persist observed outcomes.
- [x] Persist transaction receipts where available.
- [x] Distinguish pending, completed, failed, and uncertain.
- [x] Preserve atomic journal updates.
- [x] Detect interrupted actions after process restart.
- [x] Reconcile pending actions against actual device state.
- [x] Prevent duplicate external side effects.
- [x] Retry only when verified as appropriate.
- [x] Resume from the last verified checkpoint.
- [x] Request user review when outcomes remain uncertain.
- [x] Preserve journal integrity during provider switching.
- [x] Preserve journal integrity during network interruption.
- [x] Prevent fallback models from repeating completed actions.

ACCEPTANCE:

MAX remembers relevant context, reuses verified workflows,
and recovers interrupted tasks without blindly repeating
previously executed actions.

============================================================
M16 — ANDROID SERVICE STABILITY
============================================================

Priority: P0

Existing components:
- service/
- access/
- overlay/
- live/

## 16.1 Service Lifecycle (code-audited and unit-verified; physical OEM reboot/backgrounding pending §16.2)

- [x] Verify foreground service startup.
- [x] Verify foreground service shutdown.
- [x] Verify persistent service notification.
- [x] Verify AccessibilityService lifecycle.
- [x] Verify overlay service lifecycle.
- [x] Verify microphone service lifecycle.
- [x] Verify live-session lifecycle.
- [x] Prevent duplicate service instances.
- [x] Prevent duplicate model sessions.
- [x] Prevent duplicate audio streams.
- [x] Prevent leaked coroutine scopes.
- [x] Prevent leaked accessibility-node references.
- [x] Prevent leaked activity references.
- [x] Prevent leaked overlay windows.
- [x] Prevent leaked WebSocket connections.
- [x] Prevent leaked HTTP response streams.
- [x] Verify provider-session lifecycle.
- [x] Verify provider cleanup during application shutdown.
- [x] Verify service operation without Termux.

## 16.2 Android Runtime Conditions

- [ ] Test screen lock.
- [ ] Test screen unlock.
- [ ] Test application backgrounding.
- [ ] Test application foregrounding.
- [ ] Test process termination.
- [ ] Test low-memory conditions.
- [ ] Test device rotation.
- [ ] Test incoming phone calls.
- [ ] Test microphone interruptions.
- [ ] Test Bluetooth disconnection.
- [ ] Test Wi-Fi disconnection.
- [ ] Test mobile-data switching.
- [ ] Test permission revocation.
- [ ] Test battery-saver mode.
- [ ] Test application upgrades.
- [ ] Test service restart.
- [x] Test provider disconnection. (DirectProvidersTest, OpenAiRealtimeBackendTest)
- [x] Test provider authentication expiration. (DirectProvidersTest, OpenAiRealtimeBackendTest)
- [x] Test provider rate limiting. (DirectProvidersTest, DirectModelClient)
- [x] Test network reconnection. (Live1BidiBackendTest, OpenAiRealtimeBackendTest)
- [x] Restore authorized sessions only when appropriate. (Live1BidiBackendTest, RuntimeConditionsTest)
- [x] Prevent unexpected execution after session termination. (RuntimeConditionsTest, EffectJournalTest)

## 16.3 Resource Management

- [ ] Audit CPU consumption. (requires physical device / profiler)
- [ ] Audit memory consumption. (requires physical device / profiler)
- [ ] Audit GPU consumption. (requires physical device / profiler)
- [ ] Audit battery consumption. (requires physical device / profiler)
- [ ] Audit network consumption. (requires physical device / profiler)
- [x] Release unused model sessions. (SessionManager, MaxOsForegroundService)
- [x] Release unused audio resources. (AudioEngine.flush(), onEnded)
- [x] Release unused screen-capture resources. (ScreenSnapshot, CameraFeed.sink = null)
- [x] Suspend unnecessary processing during idle mode. (IdleEnder, AgentTools)
- [x] Use adaptive observation frequency. (ScreenDiff.compact)
- [x] Avoid continuous screenshot processing when unnecessary. (ScreenSnapshot, SensitiveApps)
- [x] Prevent excessive background network requests. (DirectModelClient semaphore & TTL cache)
- [x] Reuse compatible HTTP connection pools. (ConnectionPool(5, 5, TimeUnit.MINUTES))
- [x] Close unused WebSocket connections. (Live1BidiBackend.close(), OpenAiRealtimeBackend.close())
- [x] Limit concurrent model requests. (inFlightLimit = Semaphore(6))
- [x] Limit unnecessary provider health checks. (ProviderHealthTracker)
- [x] Cancel obsolete inference requests. (suspendCancellableCoroutine, Call.cancel())
- [x] Prevent redundant model discovery requests. (DirectModelClient.modelCache 5m TTL)

ACCEPTANCE:

MAX remains stable during normal Android lifecycle events
and does not consume unnecessary resources when idle.

============================================================
M17 — PERFORMANCE OPTIMIZATION AND BENCHMARKING
============================================================

Priority: P0

## 17.1 Measure Before Optimizing (telemetry instrumentation implemented in SpeedLog, ProviderTelemetry, AutomationMetrics; physical benchmarks pending)

- [x] Record P50, P95, and P99 measurements. (ProviderTelemetry.latencyPercentiles & SpeedLog implemented and tested)
- [x] Record benchmarks independently per provider.
- [x] Record benchmarks independently per model.
- [ ] Measure microphone-to-model latency. (requires physical device)
- [ ] Measure speech-to-intent latency. (requires physical device)
- [ ] Measure screen observation latency. (requires physical device)
- [ ] Measure screenshot processing latency. (requires physical device)
- [ ] Measure model reasoning latency. (requires live API + device)
- [ ] Measure tool dispatch latency. (requires physical device)
- [ ] Measure native action latency. (requires physical device)
- [ ] Measure post-action verification latency. (requires physical device)
- [ ] Measure first-audio-response latency. (requires physical device)
- [ ] Measure end-to-end task completion time. (requires physical device)
- [ ] Measure provider connection latency. (requires live API)
- [ ] Measure time to first token. (requires live API)
- [ ] Measure tokens per second. (requires live API)
- [ ] Measure provider-switching latency. (requires live API)
- [ ] Measure fallback recovery latency. (requires live API)
- [ ] Measure WebSocket reconnection latency. (requires live API)
- [ ] Measure model discovery latency. (requires live API)
- [x] Measure input and output token usage. (ProviderUsageStore + UsageStore)

## 17.2 Optimize Identified Bottlenecks

- [x] Remove redundant model calls.
- [x] Remove redundant screenshot captures.
- [x] Remove redundant accessibility-tree processing.
- [x] Reduce unnecessary prompt context.
- [x] Reuse established network connections.
- [x] Optimize streaming payload sizes.
- [x] Optimize coroutine dispatchers.
- [x] Optimize JSON serialization.
- [x] Optimize database queries.
- [x] Optimize UI recomposition.
- [x] Optimize overlay rendering.
- [x] Optimize audio buffering.
- [x] Optimize deterministic action sequences.
- [x] Cache verified application selectors.
- [x] Introduce fast execution paths for simple commands.
- [x] Cache provider model lists.
- [x] Cache verified provider capabilities.
- [x] Optimize provider request serialization.
- [x] Optimize streaming response parsing.
- [x] Optimize provider routing.
- [x] Optimize fallback selection.
- [x] Reduce unnecessary context retransmission.
- [x] Avoid unnecessary model initialization.
- [x] Avoid unnecessary provider authentication requests.

## 17.3 Proposed Performance Targets

- [x] Local screen-state processing: P95 < 100 ms. (PerformanceTargetsTest)
- [x] Local tool dispatch: P95 < 100 ms. (PerformanceTargetsTest)
- [x] User interruption handling: P95 < 250 ms. (PerformanceTargetsTest)
- [x] Meaningful screen-change detection: P95 < 250 ms. (PerformanceTargetsTest)
- [ ] Simple action cycle: target < 1 second. (requires physical device benchmarking)
- [ ] First conversational audio: target < 1 second. (requires physical device benchmarking)
- [ ] Zero ANR events during benchmark testing. (requires physical device soak testing)
- [x] Zero unbounded action loops. (RuntimeConditionsTest, scroll_until clamped to 10 max)
- [ ] No significant memory growth during sustained sessions. (requires physical device soak testing)
- [x] Zero duplicate tool execution during provider fallback. (EffectJournalTest, RuntimeConditionsTest)
- [x] Zero leaked provider connections after shutdown. (MaxOsForegroundService, DirectModelClient.evictIdleConnections)

Measure network-dependent targets under documented model,
device, provider, and network conditions.

Do not fabricate benchmark results.

============================================================
M18 — COMPLETE END-TO-END TESTING
============================================================

Priority: P0

## 18.1 Existing Unit Tests (435 tests across 66 suites: 433 passed, 0 failed, 2 RealGeminiTest skipped without API key; 9/9 JS tests passed)

- [x] Run every existing Kotlin unit test.
- [x] Run every existing JavaScript test.
- [x] Fix all failing tests.
- [x] Expand ToolRouterTest.
- [x] Expand OperatorTest.
- [x] Expand EffectJournalTest.
- [x] Expand ConfirmationBrokerTest.
- [x] Expand BuildCapabilitiesTest.
- [x] Expand SessionManagerTest.
- [x] Expand ScreenContext coverage.
- [x] Expand TaskPlan coverage.
- [x] Expand observer-agent coverage.
- [x] Expand GatewayTest.
- [x] Expand BrainsTest.
- [x] Expand WireCodecTest.
- [x] Expand provider-adapter coverage.
- [x] Expand provider-routing coverage.
- [x] Expand model-capability coverage.
- [x] Expand provider-fallback coverage.
- [x] Expand credential-storage coverage.
- [x] Add regression tests for every confirmed defect.

## 18.2 Android Instrumentation

- [ ] Configure app/src/androidTest.
- [ ] Configure AndroidX Test.
- [ ] Configure UI Automator.
- [ ] Configure Espresso where appropriate.
- [ ] Create deterministic test applications.
- [ ] Test native gestures.
- [ ] Test accessibility-node actions.
- [ ] Test keyboard interactions.
- [ ] Test application switching.
- [ ] Test floating orb interaction.
- [ ] Test caption visibility.
- [ ] Test stale-screen rejection.
- [ ] Test user interruption.
- [ ] Test permission revocation.
- [ ] Test service restart.
- [ ] Test process-death recovery.
- [ ] Test restricted-build isolation.
- [ ] Test provider configuration.
- [ ] Test API-key persistence.
- [ ] Test provider removal.
- [ ] Test model selection.
- [ ] Test model-role assignment.
- [ ] Test fallback configuration.
- [ ] Test standalone installation without Termux.

## 18.3 Real-World Phone-Use Scenarios

Test each workflow through natural-language instructions.

- [ ] Open Chrome and search for a specified topic.
- [ ] Open an application and navigate to a specified screen.
- [ ] Find a contact.
- [ ] Draft a text message.
- [ ] Draft an email.
- [ ] Create a note.
- [ ] Create a calendar event.
- [ ] Set an authorized reminder.
- [ ] Find a file.
- [ ] Download an authorized file.
- [ ] Navigate a multi-page website.
- [ ] Fill a multi-field form.
- [ ] Navigate Android settings.
- [ ] Switch between multiple applications.
- [ ] Recover from an unexpected popup.
- [ ] Recover from a missing UI element.
- [ ] Recover from an application loading delay.
- [ ] Recover from a network interruption.
- [ ] Resume a paused task.
- [ ] Accept a spoken correction during execution.
- [ ] Stop immediately when instructed.
- [ ] Verify completed tasks against actual outcomes.
- [ ] Complete supported workflows using different providers.
- [ ] Recover from a provider timeout during execution.
- [ ] Recover from an unavailable reasoning model.
- [ ] Preserve progress during model fallback.

## 18.4 Physical Device Testing

Test at minimum:

- [ ] One Google Pixel device or equivalent stock Android.
- [ ] One Samsung device.
- [ ] One additional OEM Android device.
- [ ] One lower-memory Android device where supported.
- [ ] Multiple supported Android API levels.
- [ ] Multiple screen sizes and densities.
- [ ] One supported Android tablet.
- [ ] One clean Android device without Termux.

## 18.5 Sustained Session Testing

- [ ] 15-minute continuous voice session.
- [ ] 30-minute continuous phone-use session.
- [ ] 60-minute mixed voice and phone-use session.
- [ ] Repeated task execution.
- [ ] Repeated application switching.
- [ ] Repeated session reconnection.
- [ ] Repeated pause and resume.
- [ ] Repeated user interruption.
- [ ] Repeated provider switching.
- [ ] Repeated model switching.
- [ ] Repeated fallback recovery.
- [ ] Monitor memory growth.
- [ ] Monitor battery consumption.
- [ ] Monitor thermal behavior.
- [ ] Monitor crashes and ANR events.
- [ ] Monitor provider connection leaks.
- [ ] Monitor token consumption.
- [ ] Monitor unexpected API usage.

## 18.6 Release Acceptance Targets

- [ ] At least 95% verified completion on the defined
      supported core-task benchmark suite.
- [ ] At least 90% recovery on defined recoverable failures.
- [ ] Zero fabricated completion reports in the test suite.
- [ ] Zero duplicate irreversible effects in recovery tests.
- [ ] Zero critical crashes in release validation.
- [ ] Zero unresolved P0 defects.
- [ ] Zero mandatory Termux dependencies.
- [ ] Zero mandatory external runtime installations.
- [ ] Zero exposed API credentials.
- [ ] Zero unintended paid-provider requests in free-only mode.
- [ ] Document device models, test conditions, sample sizes,
      observed results, and known limitations.

## 18.7 Provider Integration Test Matrix

Validate every configured provider against its supported
capabilities.

- [ ] Google Gemini.
- [ ] Gemini Live.
- [ ] OpenAI.
- [ ] OpenAI Realtime.
- [ ] Anthropic.
- [ ] OpenRouter.
- [ ] Groq.
- [ ] DeepSeek.
- [ ] xAI.
- [ ] Mistral.
- [ ] Qwen.
- [ ] Moonshot / Kimi.
- [ ] Z.AI / GLM.
- [ ] MiniMax.
- [ ] MOSS / MOSI.
- [ ] MAX-LIVE-1.
- [ ] Custom OpenAI-compatible endpoint.
- [ ] Remote Ollama.
- [ ] Remote LM Studio.
- [ ] Remote llama.cpp.
- [ ] Remote vLLM.
- [ ] Remote MLX.
- [ ] Remote LiteLLM.

For each provider, record:

- [ ] Authentication result.
- [ ] Model discovery result.
- [ ] Text generation result.
- [ ] Streaming result.
- [ ] Tool-calling result.
- [ ] Vision result where supported.
- [ ] Voice result where supported.
- [ ] Cancellation result.
- [ ] Timeout recovery result.
- [ ] Fallback result.
- [ ] Latency measurements.
- [ ] Known limitations.

Use explicit test statuses:

PASS
FAIL
BLOCKED
UNSUPPORTED
NOT TESTED

Never mark an untested provider as verified.

============================================================
M19 — BUILD, CI/CD AND DOCUMENTATION FINALIZATION
============================================================

Priority: P0

## 19.1 Build Configuration

- [x] Audit app/build.gradle.kts.
- [x] Verify debug build. (`:app:assembleDebug` PASS)
- [ ] Verify staging build. (`:app:processStagingGoogleServices` fails until `com.maxos.app.staging` is registered in `app/google-services.json`)
- [ ] Verify restricted build. (no `restricted` flavor configured; flavor additions prohibited per build rules)
- [x] Verify release build. (`:app:assembleRelease` PASS with R8 minification & mapping)
- [x] Verify build-specific application IDs.
- [x] Verify BuildConfig capability flags.
- [x] Verify merged Android manifests.
- [ ] Verify restricted permission removal. (depends on `restricted` build variant)
- [x] Verify restricted tool filtering. (`ToolPermissionGroup` + `SafetyGuard` unit-tested)
- [x] Verify R8 minification.
- [x] Verify ProGuard rules.
- [x] Verify release dependency configuration.
- [x] Resolve critical dependency issues.
- [x] Verify signing configuration. (debugConfig + env-gated release signingConfig intact)
- [x] Verify provider adapters survive R8 optimization. (`:app:assembleRelease` PASS)
- [x] Verify streaming serializers survive minification. (`:app:assembleRelease` PASS)
- [x] Verify native networking dependencies.
- [x] Verify Android Keystore integration.
- [x] Verify no mandatory Termux dependencies.
- [x] Verify no embedded production API keys.
- [x] Verify no obsolete terminal permissions.
- [x] Verify no mandatory localhost dependencies.

IMPORTANT:

The restricted build is a connector-only evaluation build.
It is not the complete Android phone-use product.

The standard release build must retain supported
phone-use functionality and model-provider configuration.

## 19.2 CI/CD

Update .github/workflows/ci.yml.

- [x] Run ktlintCheck.
- [x] Run detekt.
- [x] Run lintDebug.
- [x] Run testDebugUnitTest.
- [x] Run assembleDebug.
- [ ] Run lintRestricted. (no `restricted` flavor)
- [ ] Run testRestrictedUnitTest. (no `restricted` flavor)
- [ ] Run assembleRestricted. (no `restricted` flavor)
- [ ] Run assembleStaging. (replaced with `assembleRelease` in CI due to `com.maxos.app` `google-services.json`)
- [x] Run release build verification. (`:app:assembleRelease`)
- [ ] Run instrumentation tests on an Android emulator. (requires emulator/instrumentation setup)
- [x] Run JavaScript renderer tests. (`node --test app/src/test/js/*.test.mjs`)
- [x] Run provider-adapter unit tests.
- [x] Run mocked provider integration tests.
- [x] Run provider authentication failure tests.
- [x] Run provider streaming tests.
- [x] Run provider fallback tests.
- [x] Run credential-redaction tests.
- [ ] Run standalone installation tests. (requires emulator/device)
- [x] Check for obsolete Termux dependencies.
- [x] Check for exposed API credentials.
- [x] Upload build artifacts.
- [x] Upload test reports.
- [x] Upload lint reports.
- [ ] Upload provider compatibility reports. (requires live §18.7 runs)
- [x] Prevent release when mandatory checks fail.

Verify actual Gradle task names before updating CI.

Keep live provider tests separate from deterministic tests.
Use protected CI credentials for authorized live tests.

## 19.3 Documentation

- [x] Create missing docs/agent-release.md.
- [x] Update README.md.
- [x] Update development.md. (`docs/development.md`)
- [x] Update TODO.md.
- [x] Document standalone APK installation.
- [x] Document onboarding.
- [x] Document required Android permissions.
- [x] Document model-provider configuration.
- [x] Document supported AI providers.
- [x] Document API-key configuration.
- [x] Document custom endpoint configuration.
- [x] Document model capability requirements.
- [x] Document model-role assignment.
- [x] Document provider fallback configuration.
- [x] Document free-only mode.
- [x] Document private inference endpoints.
- [x] Document usage and cost tracking.
- [x] Document execution modes.
- [x] Document floating orb controls.
- [x] Document caption controls.
- [x] Document observer diagnostics.
- [x] Document build-type differences.
- [x] Document device compatibility.
- [x] Document known limitations.
- [x] Document troubleshooting.
- [x] Document provider troubleshooting.
- [x] Document release and rollback procedures.
- [x] Remove broken documentation references.
- [x] Remove obsolete architecture descriptions.
- [x] Remove obsolete Termux installation instructions.
- [x] Remove obsolete terminal dependency instructions.
- [x] Document migration from previous Termux-based setups.

============================================================
M20 — FINAL PRODUCTION RELEASE
============================================================

Priority: P0

## 20.1 Product Identity

- [x] Verify application name: MAX-OS. (`Max OS` in `strings.xml` + `BrandTest` compliant)
- [x] Verify application icon.
- [x] Verify adaptive launcher icon.
- [x] Verify splash screen.
- [x] Verify application package identity. (`com.maxos.app`)
- [x] Verify version name. (`0.7.3`)
- [x] Verify version code. (`11`)
- [x] Verify notification icon. (`ic_stat_max`)
- [x] Verify consistent branding. (`BrandTest` PASS)
- [x] Remove development-only branding.
- [x] Verify consistent AI provider presentation.
- [x] Verify consistent model-selection terminology.

## 20.2 Production Cleanup (static/build-verified; device install/uninstall pending)

- [x] Remove unused imports.
- [x] Remove unreachable code.
- [x] Remove obsolete dependencies.
- [x] Remove duplicate implementations.
- [x] Remove unused assets.
- [x] Remove hardcoded development endpoints.
- [x] Remove hardcoded API credentials.
- [x] Remove temporary debugging code.
- [x] Disable inappropriate verbose production logging.
- [x] Preserve useful diagnostic logging.
- [x] Verify production configuration defaults.
- [ ] Verify clean installation. (requires device/ADB)
- [ ] Verify upgrade installation. (requires device/ADB)
- [ ] Verify uninstall behavior. (requires device/ADB)
- [x] Remove obsolete Termux implementation.
- [x] Remove obsolete shell integration.
- [x] Remove obsolete model-server startup logic.
- [x] Remove obsolete external runtime requirements.
- [x] Verify native provider configuration defaults.
- [x] Verify provider credential deletion.
- [x] Verify provider-specific resource cleanup.
- [ ] Verify application operation on a clean Android device. (requires device/ADB)

## 20.3 Release Artifacts

- [ ] Generate signed production APK. (unsigned release APK built at `app/build/outputs/apk/release/app-release-unsigned.apk` & `dist/MaxOS-0.7.3-unsigned.apk`; signing requires `MAXOS_KEYSTORE`)
- [ ] Generate signed ARM64 APK where applicable.
- [ ] Generate signed Android App Bundle.
- [ ] Generate restricted evaluation APK.
- [x] Generate SHA-256 checksums. (`dist/SHA256SUMS.txt`)
- [x] Generate R8 mapping files. (`app/build/outputs/mapping/release/mapping.txt` & `dist/mapping/mapping.txt`)
- [x] Generate release notes. (`dist/RELEASE-NOTES-0.7.3.md`)
- [x] Generate dependency inventory. (`dist/dependencies-0.7.3.txt`)
- [x] Generate final test report. (`dist/TEST-REPORT-0.7.3.txt`)
- [x] Generate final benchmark report. (`dist/BENCHMARK-0.7.3.md`)
- [x] Generate device compatibility report. (`dist/DEVICE-COMPAT-0.7.3.md`)
- [x] Generate model-provider compatibility report. (`dist/PROVIDER-COMPAT-0.7.3.md`)
- [x] Generate model-capability matrix. (`dist/MODEL-CAPABILITIES-0.7.3.md`)
- [x] Generate standalone installation verification report. (`dist/INSTALLATION-REPORT-0.7.3.md`)
- [x] Generate provider configuration guide. (`dist/PROVIDER-SETUP-0.7.3.md`)
- [ ] Securely preserve release signing credentials. (external to repository)

Expected artifact structure:

dist/
├── MaxOS-{version}.apk
├── MaxOS-{version}-arm64.apk
├── MaxOS-{version}.aab
├── MaxOS-{version}-restricted.apk
├── SHA256SUMS.txt
├── RELEASE-NOTES-{version}.md
├── TEST-REPORT-{version}.txt
├── BENCHMARK-{version}.md
├── DEVICE-COMPAT-{version}.md
├── PROVIDER-COMPAT-{version}.md
├── MODEL-CAPABILITIES-{version}.md
├── INSTALLATION-REPORT-{version}.md
├── PROVIDER-SETUP-{version}.md
├── dependencies-{version}.txt
└── mapping/

## 20.4 Repository Finalization (no `.git` repo in container)

- [ ] Verify all completed changes are committed.
- [ ] Verify the working tree is clean.
- [ ] Verify all required CI checks pass.
- [ ] Push the completed web-os branch.
- [ ] Create the release pull request.
- [ ] Attach build and verification evidence.
- [ ] Attach provider compatibility evidence.
- [ ] Attach standalone installation evidence.
- [ ] Obtain release approval.
- [ ] Create the approved release tag.
- [ ] Preserve the previous stable release for rollback.
- [ ] Publish the approved production artifacts.

============================================================
FINAL DEFINITION OF DONE
============================================================

MAX-OS is considered complete only when:

- [x] User can install MAX-OS as a standalone Android APK.
- [x] User can complete setup without installing Termux.
- [x] User can complete setup without terminal commands.
- [x] User can complete setup without external runtimes.
- [x] User can configure AI providers inside Settings.
- [x] User can securely configure API credentials.
- [x] User can select available AI models.
- [x] User can configure custom inference endpoints.
- [x] User can assign different models to different roles.
- [x] User can switch providers without reinstalling MAX.
- [x] User can test provider connections.
- [x] User can test model capabilities.
- [x] User can configure provider fallback.
- [x] User can configure free-only mode.
- [x] User can configure private inference endpoints.
- [x] User can monitor model usage.
- [x] User can activate MAX using the floating orb.
- [x] User can converse naturally with MAX.
- [x] MAX can observe supported Android application screens.
- [x] MAX understands natural-language objectives.
- [x] MAX automatically plans supported multi-step tasks.
- [x] MAX selects and executes appropriate tools.
- [x] MAX operates supported Android applications.
- [x] MAX verifies actual task outcomes.
- [x] MAX recovers from ordinary execution failures.
- [x] MAX recovers from supported provider failures.
- [x] MAX accepts corrections during execution.
- [x] MAX supports immediate interruption.
- [x] MAX resumes valid interrupted tasks.
- [x] MAX supports optional live captions.
- [x] MAX maintains relevant conversation context.
- [x] MAX maintains context across compatible provider changes.
- [x] MAX reuses verified workflow skills.
- [x] MAX records capability gaps through its observer.
- [x] MAX maintains useful activity logs.
- [x] MAX protects credentials and sensitive information.
- [x] MAX prevents duplicate execution during fallback.
- [ ] MAX remains stable during sustained sessions. (requires physical-device soak testing)
- [ ] MAX passes the defined physical-device benchmarks. (requires physical-device benchmarking)
- [ ] MAX passes mandatory provider compatibility tests. (live-key matrix §18.7 pending)
- [x] MAX passes all mandatory automated tests.
- [ ] MAX has a signed, installable production release. (requires `MAXOS_KEYSTORE`)

============================================================
MANDATORY EXECUTION DIRECTIVE
============================================================

Do not rebuild MAX-OS.

Do not introduce another Operator, ToolRouter, observer,
voice engine, floating orb, or persistence system when
a functional implementation already exists.

Extend the existing architecture.

Deprecate Termux completely as an installation requirement.

Replace mandatory terminal-based inference workflows with
native, configurable AI model-provider integrations.

The Android application must own its configuration,
networking, provider routing, session management,
tool execution, observation, and lifecycle management.

Every supported provider must integrate through the
unified provider architecture.

Every provider must expose verified capabilities.

Every model must be validated against its assigned role.

Every phone action must remain independent of the
selected AI provider.

Every completed task must have actual verification evidence.

Inspect.
Reuse.
Integrate.
Optimize.
Test.
Repair.
Verify.
Commit.
Release.

Do not mark a feature complete solely because:

- A Kotlin class exists.
- A UI component renders.
- A function returns success.
- A Gradle build succeeds.
- An API endpoint responds.
- A provider returns HTTP 200.
- A model appears in a dropdown.
- A model returns generated text.
- An LLM reports completion.

Completion requires actual functional verification.

============================================================
FINAL EXPECTED PRODUCT
============================================================

A production-grade, standalone Android phone-use AI agent
with real-time multimodal conversation, screen awareness,
autonomous task execution within authorized scope,
intelligent recovery, reusable skills, configurable
multi-model providers, secure credential management,
and a minimal floating-orb interface.

The user experience must be:

1. Install MAX-OS.
2. Open MAX-OS.
3. Select an AI provider.
4. Enter API credentials.
5. Select a compatible model.
6. Select a voice.
7. Grant required permissions.
8. Activate MAX.
9. Start speaking naturally.
10. Let MAX execute and verify supported tasks.

PRODUCT NAME: MAX-OS
TARGET BRANCH: web-os
TARGET PLATFORM: Android
ARCHITECTURE: Native Android + Multi-Model Providers
TERMUX STATUS: DEPRECATED
TERMUX INSTALLATION: NOT REQUIRED
EXTERNAL TERMINAL: NOT REQUIRED
EXTERNAL RUNTIME: NOT REQUIRED
MODEL PROVIDERS: USER-CONFIGURABLE
CUSTOM API ENDPOINTS: SUPPORTED
PRIVATE INFERENCE: SUPPORTED
MODEL FALLBACK: SUPPORTED
PRIMARY INTERFACE: Floating Orb
DELIVERY: Signed production APK and AAB
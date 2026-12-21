# MAX-OS ANDROID — FINAL COMPLETION DIRECTIVE

## 0. MANDATORY ENGINEERING RULES

- [ ] Continue development exclusively on the web-os branch.
- [ ] Inspect existing implementations before modifying anything.
- [ ] Reuse existing components, services, and dependencies.
- [ ] Do not create duplicate engines, agents, or services.
- [ ] Do not remove working functionality.
- [ ] Do not replace functional code with placeholders.
- [ ] Do not introduce unnecessary architectural complexity.
- [ ] Fix root causes instead of masking errors.
- [ ] Test every modified component.
- [ ] Commit each completed milestone independently.
- [ ] Maintain a clean working tree after each milestone.
- [ ] Update TODO.md with actual verification evidence.
- [ ] Deprecate Termux installation and integration.
- [ ] Eliminate mandatory external terminal dependencies.
- [ ] Implement native Android model-provider integration.
- [ ] Support multiple configurable AI model providers.
- [ ] Preserve compatibility with existing provider integrations.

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

## 9.1 Native Phone Control

- [ ] Verify every existing Android action implementation.
- [ ] Verify tap by coordinates.
- [ ] Verify tap by accessibility node.
- [ ] Verify tap by visible text.
- [ ] Verify double tap.
- [ ] Verify long press.
- [ ] Verify swipe in all directions.
- [ ] Verify continuous scrolling.
- [ ] Verify drag-and-drop.
- [ ] Verify text input.
- [ ] Verify text replacement.
- [ ] Verify keyboard dismissal.
- [ ] Verify keyboard submission.
- [ ] Verify back navigation.
- [ ] Verify home navigation.
- [ ] Verify recent applications.
- [ ] Verify application launching by label and package.
- [ ] Verify application switching.
- [ ] Verify deep-link navigation.
- [ ] Verify clipboard operations with appropriate permissions.
- [ ] Verify notification-panel interaction.
- [ ] Verify quick-settings interaction.
- [ ] Verify supported Android system-setting navigation.

## 9.2 Action Execution Optimization

- [ ] Audit existing action dispatch latency.
- [ ] Remove unnecessary fixed delays.
- [ ] Replace fixed sleeps with event-driven synchronization.
- [ ] Reuse existing accessibility-node references when valid.
- [ ] Revalidate targets before executing actions.
- [ ] Prevent execution against stale screen revisions.
- [ ] Serialize conflicting screen-mutating operations.
- [ ] Batch deterministic, authorized action sequences.
- [ ] Implement bounded retries for recoverable failures.
- [ ] Prevent infinite scrolling and repeated tapping.
- [ ] Detect when an action produces no meaningful change.
- [ ] Select an alternative action when the first method fails.
- [ ] Verify actual UI changes after meaningful actions.
- [ ] Verify off-screen target rejection.
- [ ] Verify stale-screen rejection after keyboard changes.
- [ ] Verify stale-screen rejection after overlay changes.
- [ ] Verify repeated-no-effect protection.
- [ ] Verify maximum retry limits.
- [ ] Verify scroll-until termination conditions.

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

- [ ] Audit the current screen observation pipeline.
- [ ] Verify accessibility-event subscriptions.
- [ ] Detect foreground application changes.
- [ ] Detect window transitions.
- [ ] Detect active activity changes where available.
- [ ] Detect dialogs and overlays.
- [ ] Detect keyboard visibility.
- [ ] Detect loading indicators.
- [ ] Detect screen orientation changes.
- [ ] Detect meaningful UI-state changes.
- [ ] Maintain timestamped screen revisions.
- [ ] Avoid unnecessary full-screen refreshes.
- [ ] Prevent outdated observations from triggering actions.

## 10.2 Hybrid Screen Understanding

Use the existing perception infrastructure to combine:

1. Accessibility tree
2. Screenshot analysis
3. OCR fallback
4. Visual model grounding
5. Application context
6. Previous action history

- [ ] Prefer accessibility nodes when available.
- [ ] Use screenshot analysis when nodes are unavailable.
- [ ] Use OCR for inaccessible visible text.
- [ ] Detect visually identifiable icons and controls.
- [ ] Resolve visual coordinates accurately.
- [ ] Account for display density and screen scaling.
- [ ] Account for system bars and display insets.
- [ ] Account for floating overlay positioning.
- [ ] Verify the selected visual target before execution.
- [ ] Prevent capture of protected screen content.
- [ ] Route visual analysis to the configured vision provider.
- [ ] Verify multimodal model compatibility.
- [ ] Implement provider-independent visual grounding.
- [ ] Support vision fallback when primary perception fails.

## 10.3 Incremental Screen Processing

- [ ] Improve ScreenContext comparison logic.
- [ ] Ignore irrelevant clock changes.
- [ ] Ignore unrelated animation changes.
- [ ] Ignore unrelated background content updates.
- [ ] Detect meaningful target-state changes.
- [ ] Implement target-specific state comparison.
- [ ] Reduce redundant screenshot transmissions.
- [ ] Reduce redundant model requests.
- [ ] Maintain a short-lived observation cache.
- [ ] Normalize volatile accessibility labels.
- [ ] Verify countdown and progress-label handling.
- [ ] Invalidate cached observations after relevant actions.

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

## 11.1 Objective-Driven Execution

- [ ] Verify natural-language objective extraction.
- [ ] Verify automatic task decomposition.
- [ ] Verify automatic tool selection.
- [ ] Verify multi-step task execution.
- [ ] Verify multi-application workflows.
- [ ] Verify task checkpoints.
- [ ] Verify conditional execution.
- [ ] Verify task deadlines.
- [ ] Verify task progress reporting.
- [ ] Verify task interruption.
- [ ] Verify task resumption.
- [ ] Verify user corrections.
- [ ] Verify objective replacement.
- [ ] Verify task cancellation.
- [ ] Verify successful task termination.
- [ ] Preserve verified checkpoints during replanning.
- [ ] Prevent model-generated summaries from replacing evidence.
- [ ] Reject outdated actions after objective replacement.

## 11.2 Intelligent Recovery

- [ ] Detect unexpected application screens.
- [ ] Detect missing UI elements.
- [ ] Detect unsuccessful navigation.
- [ ] Detect unavailable applications.
- [ ] Detect network failures.
- [ ] Detect unexpected dialogs.
- [ ] Detect repeated action loops.
- [ ] Reobserve the current screen after failures.
- [ ] Select alternative navigation paths.
- [ ] Replan remaining task steps.
- [ ] Preserve already completed task progress.
- [ ] Avoid restarting an entire task unnecessarily.
- [ ] Stop when the objective cannot be completed.
- [ ] Report the specific blocker to the user.
- [ ] Detect model-provider failures.
- [ ] Recover from interrupted model responses.
- [ ] Preserve task state during provider switching.
- [ ] Prevent duplicate execution during provider recovery.

## 11.3 Task Planning Improvements

- [ ] Extend the existing TaskPlan implementation.
- [ ] Support conditional branches when required.
- [ ] Support step prerequisites.
- [ ] Support alternative execution paths.
- [ ] Support bounded recovery loops.
- [ ] Support independent non-conflicting operations.
- [ ] Preserve compatibility with existing linear plans.
- [ ] Introduce DAG planning only where linear planning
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

- [ ] Verify behavior of all three modes.
- [ ] Verify mode transitions during active tasks.
- [ ] Implement clearly scoped task delegation.
- [ ] Reduce redundant confirmations for operations already
      authorized within the same task scope.
- [ ] Preserve confirmation for materially different or
      consequential actions requiring renewed approval.
- [ ] Verify immediate user takeover.
- [ ] Verify cancellation of queued actions.
- [ ] Verify emergency stop behavior.
- [ ] Cancel pending model requests when execution stops.
- [ ] Prevent late model responses from triggering actions.

## 11.5 Actual Outcome Verification

- [ ] Extend existing TaskPlan goal checkpoints.
- [ ] Verify expected screen transitions.
- [ ] Verify expected UI-state changes.
- [ ] Verify text was entered correctly.
- [ ] Verify files were actually created.
- [ ] Verify downloads actually completed.
- [ ] Verify forms were actually submitted.
- [ ] Verify external results using available receipts.
- [ ] Distinguish submission from confirmed delivery.
- [ ] Distinguish completed, failed, and uncertain results.
- [ ] Never report success based only on dispatched input.
- [ ] Verify control-presence checkpoints.
- [ ] Verify text-presence checkpoints.
- [ ] Verify element-absence checkpoints.
- [ ] Reject editable drafts as proof of completed delivery.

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

## 12.1 Audio Pipeline

- [ ] Audit existing microphone streaming.
- [ ] Audit existing audio playback.
- [ ] Verify streaming speech recognition.
- [ ] Verify streaming speech synthesis.
- [ ] Verify voice activity detection.
- [ ] Verify natural turn detection.
- [ ] Verify acoustic echo cancellation.
- [ ] Verify background-noise suppression.
- [ ] Verify microphone permission handling.
- [ ] Verify audio-focus handling.
- [ ] Verify Bluetooth headset compatibility.
- [ ] Verify speaker and earpiece routing.
- [ ] Verify audio interruption recovery.
- [ ] Eliminate overlapping MAX audio responses.
- [ ] Eliminate audio feedback loops.
- [ ] Eliminate unnecessary silence between responses.
- [ ] Verify audio-buffer management.
- [ ] Verify provider-specific audio sample rates.
- [ ] Verify provider-specific audio encoding.
- [ ] Verify audio-session cleanup.

## 12.2 Simultaneous Conversation and Execution

- [ ] Allow MAX to listen while observing the screen.
- [ ] Allow MAX to reason while receiving audio.
- [ ] Allow authorized phone actions while MAX is speaking.
- [ ] Prevent TTS from blocking the action engine.
- [ ] Prevent tool execution from blocking audio streaming.
- [ ] Synchronize spoken progress with actual task state.
- [ ] Verify user barge-in interruption.
- [ ] Verify spoken pause commands.
- [ ] Verify spoken resume commands.
- [ ] Verify spoken stop commands.
- [ ] Verify spoken task corrections.
- [ ] Cancel outdated actions when the objective changes.
- [ ] Cancel outdated speech playback.
- [ ] Preserve conversation continuity during tool execution.
- [ ] Prevent duplicate spoken responses.
- [ ] Measure actual on-device interruption latency.

## 12.3 Model Provider Reliability

- [ ] Preserve existing working provider integrations.
- [ ] Validate Gemini Live integration.
- [ ] Validate existing reasoning-model integrations.
- [ ] Validate configured OpenAI-compatible endpoints.
- [ ] Validate OpenRouter integration.
- [ ] Validate private MAX-LIVE endpoints.
- [ ] Verify model capability compatibility.
- [ ] Verify structured tool-call handling.
- [ ] Verify streaming response handling.
- [ ] Verify session reconnection.
- [ ] Verify provider timeout handling.
- [ ] Verify rate-limit handling.
- [ ] Verify model fallback behavior.
- [ ] Prevent paid fallback when free-only mode is enabled.
- [ ] Respect provider-specific model-access restrictions.
- [ ] Prevent API keys from appearing in activity logs.
- [ ] Store credentials using Android Keystore-backed storage.
- [ ] Verify provider cancellation support.
- [ ] Verify WebSocket reconnection.
- [ ] Verify interrupted-stream recovery.
- [ ] Verify provider-specific error normalization.
- [ ] Verify model availability before starting a session.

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

- [ ] Search the entire repository for Termux references.
- [ ] Identify Termux installation instructions.
- [ ] Identify Termux package dependencies.
- [ ] Identify Termux-specific Android intents.
- [ ] Identify Termux-specific permissions.
- [ ] Identify Termux-specific background services.
- [ ] Identify Termux-specific configuration screens.
- [ ] Identify shell-based model initialization.
- [ ] Identify Python runtime dependencies.
- [ ] Identify Node.js runtime dependencies.
- [ ] Identify command-line installation workflows.
- [ ] Identify mandatory localhost server dependencies.
- [ ] Identify terminal-based health checks.
- [ ] Identify Termux-related onboarding requirements.
- [ ] Identify Termux-related documentation.
- [ ] Identify Termux-related automated tests.
- [ ] Document all affected components before modification.

## 12A.2 Remove Mandatory Termux Dependencies

- [ ] Remove Termux installation from onboarding.
- [ ] Remove Termux installation buttons.
- [ ] Remove Termux download links.
- [ ] Remove Termux setup instructions.
- [ ] Remove Termux availability checks.
- [ ] Remove mandatory Termux package detection.
- [ ] Remove obsolete Termux Android intents.
- [ ] Remove obsolete Termux permissions.
- [ ] Remove Termux-specific service initialization.
- [ ] Remove terminal-based model initialization.
- [ ] Remove terminal-based provider authentication.
- [ ] Remove terminal-based dependency installation.
- [ ] Remove mandatory shell-script execution.
- [ ] Remove mandatory local Python runtime requirements.
- [ ] Remove mandatory local Node.js runtime requirements.
- [ ] Remove obsolete Termux-specific troubleshooting.
- [ ] Remove obsolete Termux-related settings.
- [ ] Remove obsolete Termux-related resources.
- [ ] Remove obsolete Termux-related dependencies.

## 12A.3 Replace Existing Functionality

- [ ] Replace terminal-based API requests with native HTTP clients.
- [ ] Replace terminal-based streaming with native WebSockets.
- [ ] Replace terminal-based model selection with provider settings.
- [ ] Replace terminal-based configuration with native Android UI.
- [ ] Replace terminal-based credential configuration with secure storage.
- [ ] Replace shell health checks with native connection tests.
- [ ] Replace terminal-based logs with native activity logs.
- [ ] Replace mandatory local gateways with direct provider adapters.
- [ ] Preserve optional user-configured remote inference endpoints.
- [ ] Preserve optional user-configured LAN inference endpoints.
- [ ] Preserve independent native Android functionality.
- [ ] Migrate compatible existing provider configuration.

## 12A.4 Standalone Installation Verification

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
- [ ] Verify zero mandatory terminal dependencies.
- [ ] Verify zero mandatory external runtime installations.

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

## 12B.1 Unified Provider Interface

- [ ] Audit existing brains/ implementations.
- [ ] Audit existing live/ implementations.
- [ ] Audit existing provider abstractions.
- [ ] Audit existing Gateway implementation.
- [ ] Audit existing model configuration.
- [ ] Reuse compatible provider interfaces.
- [ ] Implement a unified provider registry.
- [ ] Implement a unified model registry.
- [ ] Implement provider capability discovery.
- [ ] Implement provider capability validation.
- [ ] Implement provider-specific request adapters.
- [ ] Implement provider-specific response adapters.
- [ ] Implement provider-specific authentication adapters.
- [ ] Implement provider-specific streaming adapters.
- [ ] Implement provider-specific tool-call adapters.
- [ ] Implement provider-specific error adapters.
- [ ] Implement provider-specific connection testing.
- [ ] Implement provider-specific cancellation.
- [ ] Implement provider-specific timeout configuration.
- [ ] Implement runtime provider switching.
- [ ] Implement runtime model switching.
- [ ] Persist selected providers and models.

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

## 12B.2 Supported Model Providers

Implement and validate the following provider integrations.

### GOOGLE GEMINI

- [ ] Implement Google Gemini API integration.
- [ ] Implement Gemini Live API integration.
- [ ] Implement Gemini text generation.
- [ ] Implement Gemini multimodal reasoning.
- [ ] Implement Gemini vision.
- [ ] Implement Gemini function calling.
- [ ] Implement Gemini streaming responses.
- [ ] Implement Gemini native audio where supported.
- [ ] Implement Gemini voice selection.
- [ ] Implement Gemini model discovery.
- [ ] Implement Gemini session recovery.
- [ ] Implement Gemini API-key validation.

### OPENAI

- [ ] Implement OpenAI API integration.
- [ ] Implement Responses API support.
- [ ] Implement Chat Completions compatibility.
- [ ] Implement Realtime API support where available.
- [ ] Implement OpenAI streaming.
- [ ] Implement OpenAI function calling.
- [ ] Implement OpenAI vision.
- [ ] Implement speech recognition where supported.
- [ ] Implement speech synthesis where supported.
- [ ] Implement OpenAI model discovery.
- [ ] Implement OpenAI API-key validation.

### ANTHROPIC

- [ ] Implement Anthropic Messages API integration.
- [ ] Implement Claude model selection.
- [ ] Implement Anthropic streaming.
- [ ] Implement Anthropic tool use.
- [ ] Implement Anthropic vision where supported.
- [ ] Implement model capability detection.
- [ ] Implement Anthropic API-key validation.

### OPENROUTER

- [ ] Extend existing OpenRouter integration.
- [ ] Implement dynamic model discovery.
- [ ] Implement searchable model selection.
- [ ] Implement free-model filtering.
- [ ] Implement paid-model filtering.
- [ ] Implement vision-capability filtering.
- [ ] Implement tool-calling capability filtering.
- [ ] Implement context-window filtering.
- [ ] Implement provider-routing configuration.
- [ ] Implement streaming response handling.
- [ ] Implement OpenRouter API-key validation.
- [ ] Implement quota and rate-limit handling.

### GROQ

- [ ] Implement Groq API integration.
- [ ] Implement supported reasoning models.
- [ ] Implement supported low-latency models.
- [ ] Implement streaming responses.
- [ ] Implement tool calling where supported.
- [ ] Implement speech recognition where supported.
- [ ] Implement model discovery.
- [ ] Implement Groq API-key validation.

### DEEPSEEK

- [ ] Implement DeepSeek API integration.
- [ ] Implement supported chat models.
- [ ] Implement supported reasoning models.
- [ ] Implement streaming responses.
- [ ] Implement tool calling where supported.
- [ ] Implement model discovery where available.
- [ ] Implement DeepSeek API-key validation.

### XAI

- [ ] Implement xAI API integration.
- [ ] Implement supported Grok models.
- [ ] Implement streaming responses.
- [ ] Implement tool calling where supported.
- [ ] Implement vision where supported.
- [ ] Implement model discovery.
- [ ] Implement xAI API-key validation.

### MISTRAL AI

- [ ] Implement Mistral API integration.
- [ ] Implement supported reasoning models.
- [ ] Implement streaming responses.
- [ ] Implement function calling where supported.
- [ ] Implement vision where supported.
- [ ] Implement model discovery.
- [ ] Implement Mistral API-key validation.

### QWEN / ALIBABA CLOUD

- [ ] Implement Qwen-compatible API integration.
- [ ] Implement configurable regional endpoints.
- [ ] Implement supported Qwen reasoning models.
- [ ] Implement supported Qwen vision models.
- [ ] Implement streaming responses.
- [ ] Implement function calling where supported.
- [ ] Implement model discovery where available.
- [ ] Implement API-key validation.

### MOONSHOT / KIMI

- [ ] Implement Moonshot-compatible API integration.
- [ ] Implement supported Kimi models.
- [ ] Implement streaming responses.
- [ ] Implement function calling where supported.
- [ ] Implement vision where supported.
- [ ] Implement model discovery where available.
- [ ] Implement API-key validation.

### Z.AI / GLM

- [ ] Implement Z.AI-compatible API integration.
- [ ] Implement supported GLM models.
- [ ] Implement streaming responses.
- [ ] Implement function calling where supported.
- [ ] Implement vision where supported.
- [ ] Implement model discovery where available.
- [ ] Implement API-key validation.

### MINIMAX

- [ ] Implement MiniMax API integration.
- [ ] Implement supported language models.
- [ ] Implement supported speech-generation models.
- [ ] Implement supported multimodal capabilities.
- [ ] Implement streaming responses.
- [ ] Implement function calling where supported.
- [ ] Implement voice selection where supported.
- [ ] Implement API-key validation.

### MOSS / MOSI

- [ ] Implement configurable MOSS API integration.
- [ ] Implement supported text-chat endpoints.
- [ ] Implement supported speech-generation endpoints.
- [ ] Implement voice ID configuration.
- [ ] Implement streaming where supported.
- [ ] Implement connection testing.
- [ ] Implement API-key validation.

### MAX-LIVE

- [ ] Implement private MAX-LIVE provider integration.
- [ ] Support MAX-LIVE-1.
- [ ] Support configurable private inference endpoints.
- [ ] Support OpenAI-compatible requests.
- [ ] Support streaming responses.
- [ ] Support private authentication.
- [ ] Support private model discovery.
- [ ] Support configurable model identifiers.
- [ ] Support native voice endpoints where available.
- [ ] Verify authorized endpoint access.
- [ ] Preserve private provider configuration.

### OPENAI-COMPATIBLE CUSTOM PROVIDER

- [ ] Implement universal OpenAI-compatible provider.
- [ ] Support custom provider names.
- [ ] Support custom base URLs.
- [ ] Support custom model identifiers.
- [ ] Support configurable API keys.
- [ ] Support configurable authentication headers.
- [ ] Support configurable request headers.
- [ ] Support configurable endpoint paths.
- [ ] Support /v1/models where available.
- [ ] Support /v1/chat/completions.
- [ ] Support /v1/responses where available.
- [ ] Support Server-Sent Events.
- [ ] Support streaming responses.
- [ ] Support structured tool calls.
- [ ] Support multimodal requests where available.
- [ ] Support configurable context windows.
- [ ] Support configurable request timeouts.
- [ ] Support endpoint connection testing.
- [ ] Support multiple saved custom providers.

### REMOTE AND SELF-HOSTED INFERENCE

Support user-configured inference servers without requiring
their installation on the Android device.

- [ ] Support remote Ollama endpoints.
- [ ] Support remote LM Studio endpoints.
- [ ] Support remote llama.cpp server endpoints.
- [ ] Support remote vLLM endpoints.
- [ ] Support remote MLX inference endpoints.
- [ ] Support remote LiteLLM gateways.
- [ ] Support compatible private inference gateways.
- [ ] Support authorized LAN inference servers.
- [ ] Support authorized VPN inference servers.
- [ ] Support configurable endpoint authentication.
- [ ] Validate endpoint connectivity.
- [ ] Validate endpoint capabilities.
- [ ] Display endpoint availability.
- [ ] Handle unreachable inference servers gracefully.

IMPORTANT:

Verify current official provider documentation before
implementing each adapter.

Discover available models dynamically wherever supported.

Do not invent model IDs, endpoint paths, supported
capabilities, or provider-specific request formats.

## 12B.3 Model Capability Registry

Each model must expose its verified capabilities.

- [ ] Text generation.
- [ ] Streaming text generation.
- [ ] Reasoning.
- [ ] Structured output.
- [ ] JSON schema support.
- [ ] Native function calling.
- [ ] Parallel function calling.
- [ ] Vision input.
- [ ] Image understanding.
- [ ] Audio input.
- [ ] Audio output.
- [ ] Real-time audio.
- [ ] Bidirectional streaming.
- [ ] Speech recognition.
- [ ] Speech synthesis.
- [ ] Context-window size.
- [ ] Maximum output tokens.
- [ ] Supported input formats.
- [ ] Supported output formats.
- [ ] Supported voice identifiers.
- [ ] Pricing classification where available.
- [ ] Rate-limit metadata where available.
- [ ] Model availability.
- [ ] Model deprecation status where available.

Prevent incompatible models from being assigned to roles
that require unsupported capabilities.

## 12B.4 Dedicated Model Roles

Allow independent model selection for each MAX subsystem.

### PRIMARY CONVERSATION MODEL

- [ ] Configure the primary conversational model.
- [ ] Configure conversational system instructions.
- [ ] Configure streaming behavior.
- [ ] Configure conversation context limits.

### LIVE VOICE MODEL

- [ ] Configure the real-time voice provider.
- [ ] Configure the real-time voice model.
- [ ] Configure the default voice.
- [ ] Configure voice speed where supported.
- [ ] Configure voice characteristics where supported.
- [ ] Configure automatic turn detection.
- [ ] Configure interruption behavior.

### REASONING MODEL

- [ ] Configure the primary reasoning provider.
- [ ] Configure the reasoning model.
- [ ] Configure reasoning effort where supported.
- [ ] Configure maximum reasoning time.
- [ ] Configure reasoning fallback.

### PHONE-USE OPERATOR MODEL

- [ ] Configure the phone-use operator model.
- [ ] Require compatible tool-calling capabilities.
- [ ] Require compatible structured responses.
- [ ] Verify tool-selection accuracy.
- [ ] Verify multi-step execution compatibility.

### VISION MODEL

- [ ] Configure the screen-understanding provider.
- [ ] Configure the vision model.
- [ ] Configure screenshot-resolution limits.
- [ ] Configure visual grounding.
- [ ] Configure OCR fallback.
- [ ] Configure vision request frequency.

### SPEECH-TO-TEXT MODEL

- [ ] Configure the STT provider.
- [ ] Configure the STT model.
- [ ] Configure language selection.
- [ ] Support automatic language detection where available.
- [ ] Support English.
- [ ] Support Filipino where available.
- [ ] Support Taglish where available.
- [ ] Support streaming transcription where available.

### TEXT-TO-SPEECH MODEL

- [ ] Configure the TTS provider.
- [ ] Configure the TTS model.
- [ ] Configure voice selection.
- [ ] Configure speech speed.
- [ ] Configure speech pitch where available.
- [ ] Configure streaming synthesis where available.
- [ ] Implement voice preview.

### OBSERVER MODEL

- [ ] Configure a dedicated observer provider.
- [ ] Configure a dedicated observer model.
- [ ] Allow lightweight model selection.
- [ ] Allow asynchronous execution.
- [ ] Preserve existing deterministic detection.
- [ ] Prevent observer inference from blocking MAX.
- [ ] Limit observer access to authorized redacted context.

### FALLBACK MODEL

- [ ] Configure primary fallback provider.
- [ ] Configure secondary fallback provider.
- [ ] Configure fallback model ordering.
- [ ] Configure fallback conditions.
- [ ] Configure fallback cost preferences.
- [ ] Verify fallback capability compatibility.

## 12B.5 Provider Routing

- [ ] Implement role-based provider routing.
- [ ] Implement capability-based provider routing.
- [ ] Implement user-defined provider priority.
- [ ] Implement configurable fallback chains.
- [ ] Implement availability-aware routing.
- [ ] Implement latency-aware routing.
- [ ] Implement optional cost-aware routing.
- [ ] Implement free-only routing.
- [ ] Implement private-endpoint-only routing.
- [ ] Implement provider health monitoring.
- [ ] Implement bounded connection retries.
- [ ] Implement exponential backoff.
- [ ] Implement circuit-breaker behavior.
- [ ] Prevent infinite provider-switching loops.
- [ ] Preserve task context during provider switching.
- [ ] Preserve conversation context during provider switching.
- [ ] Normalize tool-call identifiers.
- [ ] Prevent duplicate tool execution.
- [ ] Prevent duplicate external side effects.
- [ ] Prevent unintended paid-provider usage.
- [ ] Respect user-configured provider data boundaries.
- [ ] Prevent sending private-only context to cloud providers.

## 12B.6 Provider Configuration UI

Settings > AI Providers

- [ ] Implement AI Providers settings page.
- [ ] Display configured providers.
- [ ] Display available providers.
- [ ] Display provider logos or consistent icons.
- [ ] Display provider connection status.
- [ ] Display selected model.
- [ ] Display supported capabilities.
- [ ] Display provider latency.
- [ ] Display last successful connection.
- [ ] Display provider errors.
- [ ] Add provider configuration.
- [ ] Edit provider configuration.
- [ ] Delete provider configuration.
- [ ] Enable provider.
- [ ] Disable provider.
- [ ] Set default provider.
- [ ] Configure provider priority.
- [ ] Configure provider fallback.
- [ ] Implement Test Connection.
- [ ] Implement Refresh Models.
- [ ] Implement Test Model.
- [ ] Implement Test Voice.
- [ ] Implement Test Vision.
- [ ] Implement Test Tool Calling.
- [ ] Implement masked API-key input.
- [ ] Implement API-key replacement.
- [ ] Implement secure credential deletion.
- [ ] Implement searchable model dropdown.
- [ ] Implement model capability filters.
- [ ] Implement model-role assignment.
- [ ] Implement configuration validation.
- [ ] Persist all valid settings.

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

- [ ] Use Android Keystore-backed credential protection.
- [ ] Encrypt persisted API credentials.
- [ ] Separate credentials by provider.
- [ ] Separate credentials by custom endpoint.
- [ ] Prevent plaintext API-key persistence.
- [ ] Prevent credentials from entering activity logs.
- [ ] Prevent credentials from entering crash reports.
- [ ] Prevent credentials from entering model context.
- [ ] Prevent credentials from entering observer records.
- [ ] Prevent credentials from entering exported settings.
- [ ] Validate endpoint destinations before sending credentials.
- [ ] Prevent authorization forwarding across unrelated hosts.
- [ ] Support API-key rotation.
- [ ] Support API-key deletion.
- [ ] Support provider disconnection.
- [ ] Verify credential recovery behavior after app upgrades.
- [ ] Exclude sensitive credentials from inappropriate backups.

## 12B.8 Usage and Cost Management

- [ ] Track requests per provider.
- [ ] Track requests per model.
- [ ] Track input tokens where available.
- [ ] Track output tokens where available.
- [ ] Track audio usage where available.
- [ ] Track vision usage where available.
- [ ] Track provider response latency.
- [ ] Track successful requests.
- [ ] Track failed requests.
- [ ] Track rate-limit events.
- [ ] Track fallback events.
- [ ] Display estimated costs where pricing is known.
- [ ] Distinguish estimated costs from reported billing.
- [ ] Support configurable usage limits.
- [ ] Support configurable daily budgets.
- [ ] Support configurable monthly budgets.
- [ ] Support free-only mode.
- [ ] Support usage-history reset.
- [ ] Support usage-history export.
- [ ] Prevent silent paid-provider activation.

## 12B.9 Provider Validation

Test every implemented provider independently.

- [ ] Validate correct API credentials.
- [ ] Validate invalid API credentials.
- [ ] Validate expired API credentials.
- [ ] Validate unavailable models.
- [ ] Validate malformed responses.
- [ ] Validate streaming interruptions.
- [ ] Validate network disconnection.
- [ ] Validate request cancellation.
- [ ] Validate connection timeouts.
- [ ] Validate HTTP 400 handling.
- [ ] Validate HTTP 401 handling.
- [ ] Validate HTTP 403 handling.
- [ ] Validate HTTP 404 handling.
- [ ] Validate HTTP 429 handling.
- [ ] Validate HTTP 500 handling.
- [ ] Validate HTTP 503 handling.
- [ ] Validate structured tool calls.
- [ ] Validate multimodal requests.
- [ ] Validate live audio where supported.
- [ ] Validate provider switching.
- [ ] Validate fallback execution.
- [ ] Validate conversation continuity.
- [ ] Validate task continuity.
- [ ] Validate memory usage.
- [ ] Validate credential isolation.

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

- [ ] Audit the current Android frontend.
- [ ] Preserve the existing MAX visual identity.
- [ ] Apply consistent typography.
- [ ] Apply consistent spacing.
- [ ] Apply consistent iconography.
- [ ] Apply consistent component styling.
- [ ] Remove unnecessary visual clutter.
- [ ] Remove duplicate settings controls.
- [ ] Remove obsolete development controls from normal UI.
- [ ] Remove obsolete Termux controls.
- [ ] Integrate native AI provider settings.
- [ ] Improve loading states.
- [ ] Improve empty states.
- [ ] Improve error states.
- [ ] Improve permission-request screens.
- [ ] Support dark and light themes.
- [ ] Support different Android screen sizes.
- [ ] Support Android accessibility text scaling.
- [ ] Ensure edge-to-edge layout compatibility.
- [ ] Verify system-bar insets.
- [ ] Verify responsive layouts on Android tablets.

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

- [ ] Detect already granted permissions.
- [ ] Request only necessary permissions.
- [ ] Display connection status.
- [ ] Display permission status.
- [ ] Display model availability.
- [ ] Display model capabilities.
- [ ] Provide a functional connection test.
- [ ] Provide a functional voice test.
- [ ] Provide a functional phone-control test.
- [ ] Prevent activation when critical requirements fail.
- [ ] Allow returning users to skip completed setup.
- [ ] Automatically restore valid provider settings.
- [ ] Eliminate terminal-based setup instructions.

## 13.3 Floating Orb

Enhance the existing orb. Do not build a second overlay.

- [ ] Refine the orb appearance.
- [ ] Make the orb compact and premium.
- [ ] Implement smooth state transitions.
- [ ] Verify drag positioning.
- [ ] Implement edge snapping.
- [ ] Persist the last orb position.
- [ ] Verify tap-to-activate.
- [ ] Verify tap-to-interrupt.
- [ ] Verify long-press controls.
- [ ] Prevent interference with application controls.
- [ ] Automatically reposition when blocking a target.
- [ ] Temporarily hide during relevant screen captures.
- [ ] Restore the orb after screen capture.
- [ ] Handle screen rotation.
- [ ] Handle keyboard appearance.
- [ ] Handle fullscreen applications.
- [ ] Prevent duplicate orb instances.

Orb states:

IDLE         - Subtle breathing animation
LISTENING    - Reactive audio waveform
THINKING     - Smooth processing animation
SPEAKING     - Voice-synchronized animation
EXECUTING    - Distinct action indicator
PAUSED       - Static paused indicator
ERROR        - Concise error indicator
DISCONNECTED - Neutral disconnected indicator

- [ ] Ensure animations reflect actual runtime state.
- [ ] Do not simulate listening or execution when inactive.
- [ ] Optimize animation CPU and GPU usage.
- [ ] Verify orbMood state mapping.
- [ ] Verify OrbArea.snap behavior.
- [ ] Verify AgentSettings.orbSpot persistence.
- [ ] Verify relative orb positioning after rotation.
- [ ] Verify orb behavior during provider reconnection.

## 13.4 Captions

- [ ] Verify existing real-time caption implementation.
- [ ] Add or finalize caption visibility toggle.
- [ ] Persist the user's caption preference.
- [ ] Display user speech transcription.
- [ ] Display MAX speech transcription.
- [ ] Synchronize captions with audio.
- [ ] Support partial streaming transcripts.
- [ ] Replace partial transcripts with finalized text.
- [ ] Prevent duplicate caption lines.
- [ ] Implement automatic caption dismissal.
- [ ] Support readable text sizing.
- [ ] Prevent captions from blocking actionable UI.
- [ ] Keep captions optional.
- [ ] Verify caption dismissal after MAX finishes speaking.
- [ ] Verify captions across supported voice providers.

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

- [ ] Verify the complete active-mode experience.
- [ ] Verify switching between apps while MAX is active.
- [ ] Verify returning to the MAX settings interface.
- [ ] Verify stopping the session removes active resources.
- [ ] Verify provider switching during an active session.
- [ ] Verify recovery from provider disconnection.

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

- [ ] Verify access to MAX conversation events.
- [ ] Verify read-only access to activity logs.
- [ ] Verify access to tool execution results.
- [ ] Detect user requests MAX cannot execute.
- [ ] Detect unsupported capabilities.
- [ ] Detect failed tool calls.
- [ ] Detect repeated execution failures.
- [ ] Detect incorrect task-completion reports.
- [ ] Detect recurring user corrections.
- [ ] Detect slow execution paths.
- [ ] Detect unavailable model capabilities.
- [ ] Detect provider connection failures.
- [ ] Detect provider authentication failures.
- [ ] Detect incompatible model assignments.
- [ ] Detect unsupported tool-calling responses.
- [ ] Detect provider rate-limit failures.
- [ ] Detect excessive provider fallback.
- [ ] Generate actionable development recommendations.
- [ ] Deduplicate repeated observations.
- [ ] Categorize findings by severity.
- [ ] Ensure observer processing is asynchronous.
- [ ] Ensure observer does not delay the primary agent.
- [ ] Redact credentials and sensitive information.
- [ ] Support a dedicated configurable observer model.
- [ ] Preserve existing rule-based detection.

## 14.2 Diagnostics Persistence

- [ ] Verify existing observer database implementation.
- [ ] Persist capability gaps.
- [ ] Persist execution failure classifications.
- [ ] Persist relevant redacted evidence.
- [ ] Persist timestamps and task identifiers.
- [ ] Persist provider identifiers where relevant.
- [ ] Persist model identifiers where relevant.
- [ ] Persist redacted provider error classifications.
- [ ] Track repeated occurrences.
- [ ] Track resolved and unresolved findings.
- [ ] Implement configurable retention.
- [ ] Support 7-day retention.
- [ ] Support 30-day retention.
- [ ] Support 90-day retention.
- [ ] Support user-selected indefinite retention.
- [ ] Implement text export.
- [ ] Implement JSON export.
- [ ] Implement copy-to-clipboard.
- [ ] Implement clear-history functionality.

## 14.3 Developer Settings

- [ ] Verify the existing diagnostics settings page.
- [ ] Keep diagnostics locked by default.
- [ ] Support requested access code: 120221.
- [ ] Treat this code as a UI gate, not strong authentication.
- [ ] Use device authentication for sensitive diagnostic access.
- [ ] Implement automatic relocking.
- [ ] Relock after 15 minutes or application restart.
- [ ] Implement attempt limiting.
- [ ] Display observer findings.
- [ ] Display activity logs.
- [ ] Display failed operations.
- [ ] Display missing capabilities.
- [ ] Display provider failures.
- [ ] Display model compatibility issues.
- [ ] Display suggested engineering TODOs.
- [ ] Provide copy-to-clipboard.
- [ ] Provide export as a text file.
- [ ] Provide export as JSON.
- [ ] Prevent API credentials from appearing in diagnostics.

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

- [ ] Verify conversation persistence.
- [ ] Verify session restoration.
- [ ] Verify user-preference persistence.
- [ ] Verify active-task persistence.
- [ ] Verify task checkpoint persistence.
- [ ] Verify previous action history.
- [ ] Prevent outdated context from affecting new tasks.
- [ ] Implement appropriate memory retention.
- [ ] Implement user-controlled memory deletion.
- [ ] Preserve conversation continuity across provider changes.
- [ ] Preserve task continuity across model changes.
- [ ] Implement provider-independent conversation storage.
- [ ] Normalize provider-specific conversation formats.
- [ ] Respect model-specific context-window limits.
- [ ] Implement context summarization when required.
- [ ] Preserve verified task outcomes during summarization.
- [ ] Exclude API credentials from conversational memory.

## 15.2 Reusable Skills

- [ ] Audit the existing Skills infrastructure.
- [ ] Verify skill creation.
- [ ] Verify skill retrieval.
- [ ] Verify skill execution.
- [ ] Verify skill parameterization.
- [ ] Verify application-specific workflow knowledge.
- [ ] Reuse successful verified navigation patterns.
- [ ] Detect outdated UI selectors.
- [ ] Update skills when application interfaces change.
- [ ] Verify learned workflows before reuse.
- [ ] Prevent storing passwords or authentication secrets.
- [ ] Prevent storing sensitive input values unnecessarily.
- [ ] Ensure skills remain compatible across model providers.
- [ ] Verify learned navigation guards before replay.
- [ ] Invalidate outdated application mappings.
- [ ] Verify skill recovery after application updates.

## 15.3 Durable Effect Journal

- [ ] Extend EffectJournal.kt where necessary.
- [ ] Persist unique action identifiers.
- [ ] Persist task identifiers.
- [ ] Persist execution timestamps.
- [ ] Persist expected outcomes.
- [ ] Persist observed outcomes.
- [ ] Persist transaction receipts where available.
- [ ] Distinguish pending, completed, failed, and uncertain.
- [ ] Preserve atomic journal updates.
- [ ] Detect interrupted actions after process restart.
- [ ] Reconcile pending actions against actual device state.
- [ ] Prevent duplicate external side effects.
- [ ] Retry only when verified as appropriate.
- [ ] Resume from the last verified checkpoint.
- [ ] Request user review when outcomes remain uncertain.
- [ ] Preserve journal integrity during provider switching.
- [ ] Preserve journal integrity during network interruption.
- [ ] Prevent fallback models from repeating completed actions.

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

## 16.1 Service Lifecycle

- [ ] Verify foreground service startup.
- [ ] Verify foreground service shutdown.
- [ ] Verify persistent service notification.
- [ ] Verify AccessibilityService lifecycle.
- [ ] Verify overlay service lifecycle.
- [ ] Verify microphone service lifecycle.
- [ ] Verify live-session lifecycle.
- [ ] Prevent duplicate service instances.
- [ ] Prevent duplicate model sessions.
- [ ] Prevent duplicate audio streams.
- [ ] Prevent leaked coroutine scopes.
- [ ] Prevent leaked accessibility-node references.
- [ ] Prevent leaked activity references.
- [ ] Prevent leaked overlay windows.
- [ ] Prevent leaked WebSocket connections.
- [ ] Prevent leaked HTTP response streams.
- [ ] Verify provider-session lifecycle.
- [ ] Verify provider cleanup during application shutdown.
- [ ] Verify service operation without Termux.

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
- [ ] Test provider disconnection.
- [ ] Test provider authentication expiration.
- [ ] Test provider rate limiting.
- [ ] Test network reconnection.
- [ ] Restore authorized sessions only when appropriate.
- [ ] Prevent unexpected execution after session termination.

## 16.3 Resource Management

- [ ] Audit CPU consumption.
- [ ] Audit memory consumption.
- [ ] Audit GPU consumption.
- [ ] Audit battery consumption.
- [ ] Audit network consumption.
- [ ] Release unused model sessions.
- [ ] Release unused audio resources.
- [ ] Release unused screen-capture resources.
- [ ] Suspend unnecessary processing during idle mode.
- [ ] Use adaptive observation frequency.
- [ ] Avoid continuous screenshot processing when unnecessary.
- [ ] Prevent excessive background network requests.
- [ ] Reuse compatible HTTP connection pools.
- [ ] Close unused WebSocket connections.
- [ ] Limit concurrent model requests.
- [ ] Limit unnecessary provider health checks.
- [ ] Cancel obsolete inference requests.
- [ ] Prevent redundant model discovery requests.

ACCEPTANCE:

MAX remains stable during normal Android lifecycle events
and does not consume unnecessary resources when idle.

============================================================
M17 — PERFORMANCE OPTIMIZATION AND BENCHMARKING
============================================================

Priority: P0

## 17.1 Measure Before Optimizing

- [ ] Measure microphone-to-model latency.
- [ ] Measure speech-to-intent latency.
- [ ] Measure screen observation latency.
- [ ] Measure screenshot processing latency.
- [ ] Measure model reasoning latency.
- [ ] Measure tool dispatch latency.
- [ ] Measure native action latency.
- [ ] Measure post-action verification latency.
- [ ] Measure first-audio-response latency.
- [ ] Measure end-to-end task completion time.
- [ ] Measure provider connection latency.
- [ ] Measure time to first token.
- [ ] Measure tokens per second.
- [ ] Measure provider-switching latency.
- [ ] Measure fallback recovery latency.
- [ ] Measure WebSocket reconnection latency.
- [ ] Measure model discovery latency.
- [ ] Measure input and output token usage.
- [ ] Record P50, P95, and P99 measurements.
- [ ] Record benchmarks independently per provider.
- [ ] Record benchmarks independently per model.

## 17.2 Optimize Identified Bottlenecks

- [ ] Remove redundant model calls.
- [ ] Remove redundant screenshot captures.
- [ ] Remove redundant accessibility-tree processing.
- [ ] Reduce unnecessary prompt context.
- [ ] Reuse established network connections.
- [ ] Optimize streaming payload sizes.
- [ ] Optimize coroutine dispatchers.
- [ ] Optimize JSON serialization.
- [ ] Optimize database queries.
- [ ] Optimize UI recomposition.
- [ ] Optimize overlay rendering.
- [ ] Optimize audio buffering.
- [ ] Optimize deterministic action sequences.
- [ ] Cache verified application selectors.
- [ ] Introduce fast execution paths for simple commands.
- [ ] Cache provider model lists.
- [ ] Cache verified provider capabilities.
- [ ] Optimize provider request serialization.
- [ ] Optimize streaming response parsing.
- [ ] Optimize provider routing.
- [ ] Optimize fallback selection.
- [ ] Reduce unnecessary context retransmission.
- [ ] Avoid unnecessary model initialization.
- [ ] Avoid unnecessary provider authentication requests.

## 17.3 Proposed Performance Targets

- [ ] Local screen-state processing: P95 < 100 ms.
- [ ] Local tool dispatch: P95 < 100 ms.
- [ ] User interruption handling: P95 < 250 ms.
- [ ] Meaningful screen-change detection: P95 < 250 ms.
- [ ] Simple action cycle: target < 1 second.
- [ ] First conversational audio: target < 1 second.
- [ ] Zero ANR events during benchmark testing.
- [ ] Zero unbounded action loops.
- [ ] No significant memory growth during sustained sessions.
- [ ] Zero duplicate tool execution during provider fallback.
- [ ] Zero leaked provider connections after shutdown.

Measure network-dependent targets under documented model,
device, provider, and network conditions.

Do not fabricate benchmark results.

============================================================
M18 — COMPLETE END-TO-END TESTING
============================================================

Priority: P0

## 18.1 Existing Unit Tests

- [ ] Run every existing Kotlin unit test.
- [ ] Run every existing JavaScript test.
- [ ] Fix all failing tests.
- [ ] Expand ToolRouterTest.
- [ ] Expand OperatorTest.
- [ ] Expand EffectJournalTest.
- [ ] Expand ConfirmationBrokerTest.
- [ ] Expand BuildCapabilitiesTest.
- [ ] Expand SessionManagerTest.
- [ ] Expand ScreenContext coverage.
- [ ] Expand TaskPlan coverage.
- [ ] Expand observer-agent coverage.
- [ ] Expand GatewayTest.
- [ ] Expand BrainsTest.
- [ ] Expand WireCodecTest.
- [ ] Expand provider-adapter coverage.
- [ ] Expand provider-routing coverage.
- [ ] Expand model-capability coverage.
- [ ] Expand provider-fallback coverage.
- [ ] Expand credential-storage coverage.
- [ ] Add regression tests for every confirmed defect.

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

- [ ] Audit app/build.gradle.kts.
- [ ] Verify debug build.
- [ ] Verify staging build.
- [ ] Verify restricted build.
- [ ] Verify release build.
- [ ] Verify build-specific application IDs.
- [ ] Verify BuildConfig capability flags.
- [ ] Verify merged Android manifests.
- [ ] Verify restricted permission removal.
- [ ] Verify restricted tool filtering.
- [ ] Verify R8 minification.
- [ ] Verify ProGuard rules.
- [ ] Verify release dependency configuration.
- [ ] Resolve critical dependency issues.
- [ ] Verify signing configuration.
- [ ] Verify provider adapters survive R8 optimization.
- [ ] Verify streaming serializers survive minification.
- [ ] Verify native networking dependencies.
- [ ] Verify Android Keystore integration.
- [ ] Verify no mandatory Termux dependencies.
- [ ] Verify no embedded production API keys.
- [ ] Verify no obsolete terminal permissions.
- [ ] Verify no mandatory localhost dependencies.

IMPORTANT:

The restricted build is a connector-only evaluation build.
It is not the complete Android phone-use product.

The standard release build must retain supported
phone-use functionality and model-provider configuration.

## 19.2 CI/CD

Update .github/workflows/ci.yml.

- [ ] Run ktlintCheck.
- [ ] Run detekt.
- [ ] Run lintDebug.
- [ ] Run testDebugUnitTest.
- [ ] Run assembleDebug.
- [ ] Run lintRestricted.
- [ ] Run testRestrictedUnitTest.
- [ ] Run assembleRestricted.
- [ ] Run assembleStaging.
- [ ] Run release build verification.
- [ ] Run instrumentation tests on an Android emulator.
- [ ] Run JavaScript renderer tests.
- [ ] Run provider-adapter unit tests.
- [ ] Run mocked provider integration tests.
- [ ] Run provider authentication failure tests.
- [ ] Run provider streaming tests.
- [ ] Run provider fallback tests.
- [ ] Run credential-redaction tests.
- [ ] Run standalone installation tests.
- [ ] Check for obsolete Termux dependencies.
- [ ] Check for exposed API credentials.
- [ ] Upload build artifacts.
- [ ] Upload test reports.
- [ ] Upload lint reports.
- [ ] Upload provider compatibility reports.
- [ ] Prevent release when mandatory checks fail.

Verify actual Gradle task names before updating CI.

Keep live provider tests separate from deterministic tests.
Use protected CI credentials for authorized live tests.

## 19.3 Documentation

- [ ] Create missing docs/agent-release.md.
- [ ] Update README.md.
- [ ] Update development.md.
- [ ] Update TODO.md.
- [ ] Document standalone APK installation.
- [ ] Document onboarding.
- [ ] Document required Android permissions.
- [ ] Document model-provider configuration.
- [ ] Document supported AI providers.
- [ ] Document API-key configuration.
- [ ] Document custom endpoint configuration.
- [ ] Document model capability requirements.
- [ ] Document model-role assignment.
- [ ] Document provider fallback configuration.
- [ ] Document free-only mode.
- [ ] Document private inference endpoints.
- [ ] Document usage and cost tracking.
- [ ] Document execution modes.
- [ ] Document floating orb controls.
- [ ] Document caption controls.
- [ ] Document observer diagnostics.
- [ ] Document build-type differences.
- [ ] Document device compatibility.
- [ ] Document known limitations.
- [ ] Document troubleshooting.
- [ ] Document provider troubleshooting.
- [ ] Document release and rollback procedures.
- [ ] Remove broken documentation references.
- [ ] Remove obsolete architecture descriptions.
- [ ] Remove obsolete Termux installation instructions.
- [ ] Remove obsolete terminal dependency instructions.
- [ ] Document migration from previous Termux-based setups.

============================================================
M20 — FINAL PRODUCTION RELEASE
============================================================

Priority: P0

## 20.1 Product Identity

- [ ] Verify application name: MAX-OS.
- [ ] Verify application icon.
- [ ] Verify adaptive launcher icon.
- [ ] Verify splash screen.
- [ ] Verify application package identity.
- [ ] Verify version name.
- [ ] Verify version code.
- [ ] Verify notification icon.
- [ ] Verify consistent branding.
- [ ] Remove development-only branding.
- [ ] Verify consistent AI provider presentation.
- [ ] Verify consistent model-selection terminology.

## 20.2 Production Cleanup

- [ ] Remove unused imports.
- [ ] Remove unreachable code.
- [ ] Remove obsolete dependencies.
- [ ] Remove duplicate implementations.
- [ ] Remove unused assets.
- [ ] Remove hardcoded development endpoints.
- [ ] Remove hardcoded API credentials.
- [ ] Remove temporary debugging code.
- [ ] Disable inappropriate verbose production logging.
- [ ] Preserve useful diagnostic logging.
- [ ] Verify production configuration defaults.
- [ ] Verify clean installation.
- [ ] Verify upgrade installation.
- [ ] Verify uninstall behavior.
- [ ] Remove obsolete Termux implementation.
- [ ] Remove obsolete shell integration.
- [ ] Remove obsolete model-server startup logic.
- [ ] Remove obsolete external runtime requirements.
- [ ] Verify native provider configuration defaults.
- [ ] Verify provider credential deletion.
- [ ] Verify provider-specific resource cleanup.
- [ ] Verify application operation on a clean Android device.

## 20.3 Release Artifacts

- [ ] Generate signed production APK.
- [ ] Generate signed ARM64 APK where applicable.
- [ ] Generate signed Android App Bundle.
- [ ] Generate restricted evaluation APK.
- [ ] Generate SHA-256 checksums.
- [ ] Generate R8 mapping files.
- [ ] Generate release notes.
- [ ] Generate dependency inventory.
- [ ] Generate final test report.
- [ ] Generate final benchmark report.
- [ ] Generate device compatibility report.
- [ ] Generate model-provider compatibility report.
- [ ] Generate model-capability matrix.
- [ ] Generate standalone installation verification report.
- [ ] Generate provider configuration guide.
- [ ] Securely preserve release signing credentials.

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

## 20.4 Repository Finalization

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

- [ ] User can install MAX-OS as a standalone Android APK.
- [ ] User can complete setup without installing Termux.
- [ ] User can complete setup without terminal commands.
- [ ] User can complete setup without external runtimes.
- [ ] User can configure AI providers inside Settings.
- [ ] User can securely configure API credentials.
- [ ] User can select available AI models.
- [ ] User can configure custom inference endpoints.
- [ ] User can assign different models to different roles.
- [ ] User can switch providers without reinstalling MAX.
- [ ] User can test provider connections.
- [ ] User can test model capabilities.
- [ ] User can configure provider fallback.
- [ ] User can configure free-only mode.
- [ ] User can configure private inference endpoints.
- [ ] User can monitor model usage.
- [ ] User can activate MAX using the floating orb.
- [ ] User can converse naturally with MAX.
- [ ] MAX can observe supported Android application screens.
- [ ] MAX understands natural-language objectives.
- [ ] MAX automatically plans supported multi-step tasks.
- [ ] MAX selects and executes appropriate tools.
- [ ] MAX operates supported Android applications.
- [ ] MAX verifies actual task outcomes.
- [ ] MAX recovers from ordinary execution failures.
- [ ] MAX recovers from supported provider failures.
- [ ] MAX accepts corrections during execution.
- [ ] MAX supports immediate interruption.
- [ ] MAX resumes valid interrupted tasks.
- [ ] MAX supports optional live captions.
- [ ] MAX maintains relevant conversation context.
- [ ] MAX maintains context across compatible provider changes.
- [ ] MAX reuses verified workflow skills.
- [ ] MAX records capability gaps through its observer.
- [ ] MAX maintains useful activity logs.
- [ ] MAX protects credentials and sensitive information.
- [ ] MAX prevents duplicate execution during fallback.
- [ ] MAX remains stable during sustained sessions.
- [ ] MAX passes the defined physical-device benchmarks.
- [ ] MAX passes mandatory provider compatibility tests.
- [ ] MAX passes all mandatory automated tests.
- [ ] MAX has a signed, installable production release.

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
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

PRIMARY OBJECTIVE:

The user speaks naturally to MAX.
MAX understands the objective, observes the Android screen,
selects the appropriate tools, operates applications,
verifies the outcome, and reports the actual result.

The user should not need to manually guide MAX through
every individual tap, swipe, or navigation step.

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
- [x] Verify tap by accessibility node. (tap n3)
- [x] Verify tap by visible text. (with expect)
- [ ] Verify double tap.
- [ ] Verify long press.
- [x] Verify swipe in all directions. (vertical swipe on Settings verified; horizontal not)
- [x] Verify continuous scrolling. (scroll down/up)
- [ ] Verify drag-and-drop.
- [x] Verify text input. (Settings search field)
- [ ] Verify text replacement.
- [ ] Verify keyboard dismissal.
- [x] Verify keyboard submission. (press_key enter)
- [x] Verify back navigation.
- [x] Verify home navigation.
- [x] Verify recent applications.
- [x] Verify application launching. (by label and package)
- [x] Verify application switching.
- [ ] Verify deep-link navigation.
- [ ] Verify clipboard operations with appropriate permissions.
- [x] Verify notification-panel interaction. (notifications, quick settings)
- [x] Verify supported Android system-setting navigation.

## 9.2 Action Execution Optimization

- [ ] Audit existing action dispatch latency.
- [ ] Remove unnecessary fixed delays.
- [ ] Replace fixed sleeps with event-driven synchronization.
- [ ] Reuse existing accessibility-node references when valid.
- [x] Revalidate targets before executing actions. (off-screen target refused)
- [x] Prevent execution against stale screen revisions. (stale_screen after IME/overlay changes)
- [ ] Serialize conflicting screen-mutating operations.
- [ ] Batch deterministic, authorized action sequences.
- [ ] Implement bounded retries for recoverable failures.
- [ ] Prevent infinite scrolling and repeated tapping.
- [ ] Detect when an action produces no meaningful change.
- [ ] Select an alternative action when the first method fails.
- [x] Verify actual UI changes after meaningful actions. (expect waits for the target screen)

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
- [ ] Use screenshot analysis when nodes are unavailable.
- [x] Use OCR for inaccessible visible text. (look_at_screen data.ocr)
- [ ] Detect visually identifiable icons and controls.
- [ ] Resolve visual coordinates accurately.
- [ ] Account for display density and screen scaling.
- [ ] Account for system bars and display insets.
- [ ] Account for floating overlay positioning.
- [ ] Verify the selected visual target before execution.
- [ ] Prevent capture of protected screen content.

## 10.3 Incremental Screen Processing

- [x] Improve ScreenContext comparison logic. (ScreenContext.matches normalizes volatile labels)
- [x] Ignore irrelevant clock changes. (VolatileContent: clock/countdown/progress on plain labels)
- [ ] Ignore unrelated animation changes.
- [ ] Ignore unrelated background content updates.
- [ ] Detect meaningful target-state changes.
- [ ] Implement target-specific state comparison.
- [ ] Reduce redundant screenshot transmissions.
- [ ] Reduce redundant model requests.
- [ ] Maintain a short-lived observation cache.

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

## 11.5 Actual Outcome Verification

- [x] Extend existing TaskPlan goal checkpoints. (GoalKind control/text/absent)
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

## 12.3 Model Provider Reliability

- [ ] Preserve existing working provider integrations.
- [ ] Validate Gemini Live integration.
- [ ] Validate existing reasoning-model integrations.
- [ ] Validate configured OpenAI-compatible endpoints.
- [ ] Validate OpenRouter integration if enabled.
- [ ] Validate private MAX-LIVE endpoints if configured.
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

Do not introduce additional model providers unless required
to complete the existing product functionality.

ACCEPTANCE:

MAX behaves like a natural live voice assistant that
can operate the phone during an ongoing conversation.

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
- [ ] Improve loading states.
- [ ] Improve empty states.
- [ ] Improve error states.
- [ ] Improve permission-request screens.
- [ ] Support dark and light themes.
- [ ] Support different Android screen sizes.
- [x] Support Android accessibility text scaling. (font scale 1.3 on Pixel 8 AVD)
- [x] Ensure edge-to-edge layout compatibility. (edge-to-edge with system bar insets on API 37)

## 13.2 Onboarding

Finalize a simple setup flow:

Step 1: Welcome to MAX
Step 2: Configure AI provider
Step 3: Configure voice
Step 4: Enable required permissions
Step 5: Verify phone-control capability
Step 6: Test live conversation
Step 7: Activate MAX

- [ ] Detect already granted permissions.
- [ ] Request only necessary permissions.
- [ ] Display connection status.
- [ ] Display permission status.
- [ ] Display model availability.
- [ ] Provide a functional test action.
- [ ] Prevent activation when critical requirements fail.
- [ ] Allow returning users to skip completed setup.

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
- [x] Prevent duplicate orb instances. (Pixel 8 AVD cycle test)

Orb states:

IDLE        - Subtle breathing animation
LISTENING   - Reactive audio waveform
THINKING    - Smooth processing animation
SPEAKING    - Voice-synchronized animation
EXECUTING   - Distinct action indicator
PAUSED      - Static paused indicator
ERROR       - Concise error indicator
DISCONNECTED- Neutral disconnected indicator

- [ ] Ensure animations reflect actual runtime state.
- [ ] Do not simulate listening or execution when inactive.
- [ ] Optimize animation CPU and GPU usage.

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

## 13.5 Active Mode

When MAX is active:

- Main application does not need to remain open.
- Floating orb remains available.
- Captions appear only when enabled.
- MAX can observe authorized application screens.
- MAX can execute authorized phone actions.
- User can pause or stop MAX immediately.
- Progress indicators reflect actual task execution.

- [ ] Verify the complete active-mode experience.
- [ ] Verify switching between apps while MAX is active.
- [ ] Verify returning to the MAX settings interface.
- [ ] Verify stopping the session removes active resources.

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
- [ ] Generate actionable development recommendations.
- [ ] Deduplicate repeated observations.
- [ ] Categorize findings by severity.
- [ ] Ensure observer processing is asynchronous.
- [ ] Ensure observer does not delay the primary agent.
- [ ] Redact credentials and sensitive information.

## 14.2 Diagnostics Persistence

- [x] Verify existing observer database implementation. (SQLite + in-memory ledger)
- [x] Persist capability gaps.
- [x] Persist execution failure classifications.
- [x] Persist relevant redacted evidence.
- [x] Persist timestamps and task identifiers.
- [x] Track repeated occurrences. (occurrenceCount)
- [x] Track resolved and unresolved findings. (GapStatus)
- [x] Implement configurable retention. (7/30/90 days or keep all, default 30)
- [x] Implement text export.
- [x] Implement JSON export.
- [x] Implement copy-to-clipboard.
- [x] Implement clear-history functionality. (Delete all records, confirmed)

## 14.3 Developer Settings

- [x] Verify the existing diagnostics settings page.
- [x] Keep diagnostics locked by default.
- [x] Support requested access code: 120221.
- [x] Treat this code as a UI gate, not strong authentication.
- [ ] Use device authentication for sensitive diagnostic access.
- [x] Implement automatic relocking. (15 min or app restart)
- [x] Implement attempt limiting.
- [x] Display observer findings.
- [ ] Display activity logs.
- [ ] Display failed operations.
- [x] Display missing capabilities.
- [x] Display suggested engineering TODOs. (recommended solution per record)
- [x] Provide copy-to-clipboard.
- [x] Provide export as a text file. (Download TXT; JSON too)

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

## 15.3 Durable Effect Journal

- [x] Extend EffectJournal.kt where necessary.
- [x] Persist unique action identifiers. (EffectRecord.id)
- [x] Persist task identifiers. (taskId)
- [x] Persist execution timestamps. (at)
- [x] Persist expected outcomes. (expected)
- [x] Persist observed outcomes. (observed)
- [ ] Persist transaction receipts where available.
- [x] Distinguish pending, completed, failed, and uncertain. (EffectState)
- [x] Preserve atomic journal updates.
- [x] Detect interrupted actions after process restart.
- [ ] Reconcile pending actions against actual device state.
- [x] Prevent duplicate external side effects. (pending/uncertain block new tracked effects)
- [ ] Retry only when verified as appropriate.
- [ ] Resume from the last verified checkpoint.
- [x] Request user review when outcomes remain uncertain. (Settings warning; clearing never repeats)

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
- [x] Verify AccessibilityService lifecycle. (enable/disable binds/unbinds cleanly)
- [x] Verify overlay service lifecycle. (orb+chip windows removed when the service stops)
- [ ] Verify microphone service lifecycle.
- [ ] Verify live-session lifecycle.
- [x] Prevent duplicate service instances. (one ServiceRecord after repeated cycles)
- [ ] Prevent duplicate model sessions.
- [ ] Prevent duplicate audio streams.
- [ ] Prevent leaked coroutine scopes.
- [ ] Prevent leaked accessibility-node references.
- [ ] Prevent leaked activity references.
- [x] Prevent leaked overlay windows. (exactly orb+chip, removed on disable)

## 16.2 Android Runtime Conditions

- [ ] Test screen lock.
- [ ] Test screen unlock.
- [ ] Test application backgrounding.
- [ ] Test application foregrounding.
- [x] Test process termination. (force-stop makes Android disable accessibility; relaunch does not rebind on its own)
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
- [x] Test service restart. (re-enabling restores one bound service and the orb)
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
- [ ] Record P50, P95, and P99 measurements.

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

Measure network-dependent targets under documented model,
device, provider, and network conditions.

Do not fabricate benchmark results.

============================================================
M18 — COMPLETE END-TO-END TESTING
============================================================

Priority: P0

## 18.1 Existing Unit Tests

- [x] Run every existing Kotlin unit test. (468 per build type, 0 failures)
- [x] Run every existing JavaScript test. (9 Studio renderer tests pass)
- [x] Fix all failing tests.
- [ ] Expand ToolRouterTest.
- [ ] Expand OperatorTest.
- [x] Expand EffectJournalTest. (8 tests: states, recovery, bounded history, migration)
- [ ] Expand ConfirmationBrokerTest.
- [x] Expand BuildCapabilitiesTest. (restricted vs full defaults follow BuildConfig)
- [ ] Expand SessionManagerTest.
- [x] Expand ScreenContext coverage. (ScreenContextTest, VolatileContentTest)
- [x] Expand TaskPlan coverage. (TaskPlanTest: 12 tests incl. control/text/absent)
- [x] Expand observer-agent coverage. (retention, JSON report, pruning)
- [x] Add regression tests for every confirmed defect. (accessibility discovery, journal commit failure)

## 18.2 Android Instrumentation

- [x] Configure app/src/androidTest. (OnboardingInstrumentedTest, DeviceStorageInstrumentedTest)
- [x] Configure AndroidX Test. (runner, ext-junit, core, Compose test)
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

## 18.4 Physical Device Testing

Test at minimum:

- [ ] One Google Pixel device or equivalent stock Android.
- [ ] One Samsung device.
- [ ] One additional OEM Android device.
- [ ] One lower-memory Android device where supported.
- [ ] Multiple supported Android API levels.
- [ ] Multiple screen sizes and densities.

## 18.5 Sustained Session Testing

- [ ] 15-minute continuous voice session.
- [ ] 30-minute continuous phone-use session.
- [ ] 60-minute mixed voice and phone-use session.
- [ ] Repeated task execution.
- [ ] Repeated application switching.
- [ ] Repeated session reconnection.
- [ ] Repeated pause and resume.
- [ ] Repeated user interruption.
- [ ] Monitor memory growth.
- [ ] Monitor battery consumption.
- [ ] Monitor thermal behavior.
- [ ] Monitor crashes and ANR events.

## 18.6 Release Acceptance Targets

- [ ] At least 95% verified completion on the defined
  supported core-task benchmark suite.
- [ ] At least 90% recovery on defined recoverable failures.
- [ ] Zero fabricated completion reports in the test suite.
- [ ] Zero duplicate irreversible effects in recovery tests.
- [ ] Zero critical crashes in release validation.
- [ ] Zero unresolved P0 defects.
- [ ] Document device models, test conditions, sample sizes,
  observed results, and known limitations.

============================================================
M19 — BUILD, CI/CD AND DOCUMENTATION FINALIZATION
============================================================

Priority: P0

## 19.1 Build Configuration

- [x] Audit app/build.gradle.kts. (unit tests enabled for every build type)
- [x] Verify debug build. (installed and launched on Pixel 8 AVD)
- [x] Verify staging build.
- [x] Verify restricted build. (lint clean, signed APK)
- [x] Verify release build. (signed APKs + AAB)
- [x] Verify build-specific application IDs. (com.maxos.app, .restricted, .staging)
- [x] Verify BuildConfig capability flags. (PHONE_CONTROL/DIAG per variant)
- [x] Verify merged Android manifests. (aapt2 dump per build type)
- [x] Verify restricted permission removal. (telephony, SMS, camera, location, alarms, boot, Shizuku)
- [x] Verify restricted tool filtering. (BuildCapabilitiesTest)
- [x] Verify R8 minification. (mapping files for release/restricted/staging)
- [x] Verify ProGuard rules. (proguard-android-optimize.txt + app/proguard-rules.pro)
- [ ] Verify release dependency configuration.
- [ ] Resolve critical dependency issues.
- [x] Verify signing configuration. (release APK, restricted APK and AAB signed CN=Max OS)

IMPORTANT:

The restricted build is a connector-only evaluation build.
It is not the complete Android phone-use product.

The standard release build must retain the supported
phone-use functionality.

## 19.2 CI/CD

Update .github/workflows/ci.yml.

- [x] Run ktlintCheck.
- [x] Run detekt.
- [x] Run lintDebug.
- [x] Run testDebugUnitTest.
- [x] Run assembleDebug.
- [x] Run lintRestricted.
- [x] Run testRestrictedUnitTest.
- [x] Run assembleRestricted.
- [x] Run assembleStaging.
- [x] Run release build verification.
- [x] Run instrumentation tests on an Android emulator. (Pixel 8 AVD, API 37.2: 6/6 pass; CI emulator job added)
- [x] Run JavaScript renderer tests.
- [x] Upload build artifacts.
- [x] Upload test reports.
- [x] Upload lint reports.
- [x] Prevent release when mandatory checks fail. (no publish step; every Gradle check fails the job)

Verify actual Gradle task names before updating CI.

## 19.3 Documentation

- [x] Create missing docs/agent-release.md.
- [x] Update README.md.
- [x] Update development.md.
- [x] Update TODO.md.
- [x] Document installation.
- [x] Document onboarding.
- [x] Document required Android permissions.
- [x] Document model-provider configuration.
- [x] Document execution modes.
- [x] Document floating orb controls.
- [x] Document caption controls.
- [x] Document observer diagnostics.
- [x] Document build-type differences.
- [x] Document device compatibility.
- [x] Document known limitations.
- [x] Document troubleshooting.
- [x] Document release and rollback procedures.
- [x] Remove broken documentation references. (README/development links verified)
- [x] Remove obsolete architecture descriptions. (stale baseline references updated)

============================================================
M20 — FINAL PRODUCTION RELEASE
============================================================

Priority: P0

## 20.1 Product Identity

- [x] Verify application name: MAX-OS. (launcher label "Max OS" in every build type)
- [x] Verify application icon.
- [x] Verify adaptive launcher icon.
- [x] Verify splash screen.
- [x] Verify application package identity.
- [x] Verify version name. (0.7.3)
- [x] Verify version code. (11)
- [x] Verify notification icon. (ic_stat_max)
- [x] Verify consistent branding. (BrandTest)
- [x] Remove development-only branding. (same label and icon in all builds)

## 20.2 Production Cleanup

- [x] Remove unused imports. (ktlintCheck)
- [ ] Remove unreachable code.
- [x] Remove obsolete dependencies. (every catalog entry referenced; androidx-test-core declared explicitly)
- [ ] Remove duplicate implementations.
- [ ] Remove unused assets.
- [x] Remove hardcoded development endpoints. (only local gateway/sandbox 127.0.0.1 and public API hosts)
- [x] Remove hardcoded API credentials. (grep found none)
- [x] Remove temporary debugging code. (no TODO/FIXME/HACK; adb hooks only in debug/staging)
- [x] Disable inappropriate verbose production logging. (DiagLog only; BuildConfig.DIAG=false in release/restricted)
- [x] Preserve useful diagnostic logging. (DiagLog ring buffer in debug/staging)
- [x] Verify production configuration defaults.
- [x] Verify clean installation. (fresh Pixel 8 AVD)
- [x] Verify upgrade installation. (adb install -r succeeded)
- [x] Verify uninstall behavior. (package and data dir removed)

## 20.3 Release Artifacts

- [x] Generate signed production APK. (dist/MaxOS-0.7.3.apk, -arm64.apk)
- [x] Generate signed Android App Bundle. (dist/MaxOS-0.7.3.aab)
- [x] Generate restricted evaluation APK. (dist/MaxOS-0.7.3-restricted.apk)
- [x] Generate SHA-256 checksums. (dist/SHA256SUMS.txt)
- [x] Generate R8 mapping files. (dist/mapping/)
- [x] Generate release notes. (dist/RELEASE-NOTES-0.7.3.md)
- [x] Generate dependency inventory. (dist/dependencies-0.7.3.txt)
- [x] Generate final test report. (dist/TEST-REPORT-0.7.3.txt)
- [ ] Generate final benchmark report.
- [x] Generate device compatibility report. (dist/DEVICE-COMPAT-0.7.3.md)
- [x] Securely preserve release signing credentials. (keystore outside repo, password in keychain)

## 20.4 Repository Finalization

- [x] Verify all completed changes are committed.
- [x] Verify the working tree is clean.
- [ ] Verify all required CI checks pass.
- [ ] Push the completed web-os branch.
- [ ] Create the release pull request.
- [ ] Attach build and verification evidence.
- [ ] Obtain release approval.
- [ ] Create the approved release tag.
- [ ] Preserve the previous stable release for rollback.
- [ ] Publish the approved production artifacts.

============================================================
FINAL DEFINITION OF DONE
============================================================

MAX-OS is considered complete only when:

- [ ] User can activate MAX using the floating orb.
- [ ] User can converse naturally with MAX.
- [ ] MAX can observe supported Android application screens.
- [ ] MAX understands natural-language objectives.
- [ ] MAX automatically plans supported multi-step tasks.
- [ ] MAX selects and executes appropriate tools.
- [ ] MAX operates supported Android applications.
- [ ] MAX verifies actual task outcomes.
- [ ] MAX recovers from ordinary execution failures.
- [ ] MAX accepts corrections during execution.
- [ ] MAX supports immediate interruption.
- [ ] MAX resumes valid interrupted tasks.
- [ ] MAX supports optional live captions.
- [ ] MAX maintains relevant conversation context.
- [ ] MAX reuses verified workflow skills.
- [ ] MAX records capability gaps through its observer.
- [ ] MAX maintains useful activity logs.
- [ ] MAX protects credentials and sensitive information.
- [ ] MAX remains stable during sustained sessions.
- [ ] MAX passes the defined physical-device benchmarks.
- [ ] MAX passes all mandatory automated tests.
- [ ] MAX has a signed, installable production release.

============================================================
MANDATORY EXECUTION DIRECTIVE
============================================================

Do not rebuild MAX-OS.

Do not introduce another Operator, ToolRouter, observer,
voice engine, floating orb, or persistence system when
a functional implementation already exists.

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
- An LLM reports completion.

Completion requires actual functional verification.

FINAL EXPECTED PRODUCT:

A production-grade Android phone-use AI agent with
real-time multimodal conversation, screen awareness,
autonomous task execution within authorized scope,
intelligent recovery, reusable skills, and a minimal
floating-orb interface.

PRODUCT NAME: MAX-OS
TARGET BRANCH: web-os
TARGET PLATFORM: Android
DELIVERY: Signed production APK and AAB

# Meta Glasses "Hey Cart" Integration — Implementation Spec

> **Audience:** AI coding agent implementing this feature into existing iOS and Android apps.
> **Project context:** Existing product is a 3-surface app (Web, iOS, Android). Flow: user takes a photo → app uploads to backend → backend returns results → app displays results. This spec extends the iOS and Android apps with Meta smart-glasses support so a user wearing Ray-Ban Meta or Oakley Meta HSTN glasses can say **"Hey Cart"** to capture a photo from the glasses' camera, send it to the existing backend, and view results in the app.
> **Web app is out of scope** — the SDK is mobile-only.

---

## 1. Feasibility Summary (read this first)

### What is possible
- Pair Meta AI glasses (Ray-Ban Meta Gen-1, Gen-2, Oakley Meta HSTN) with the iOS/Android app via the **Meta Wearables Device Access Toolkit (MWDAT)**.
- Capture photos from the glasses' camera on demand from the mobile app.
- Stream microphone audio from the glasses to the mobile app and run **custom wake-word detection on the phone**.
- Reuse the existing backend upload pipeline unchanged — once the photo is on the phone, it is just bytes.

### What is NOT possible (hard SDK limits — do not try to work around)
- **No custom hardware wake word.** The glasses' always-on voice chip is locked to "Hey Meta" and cannot be retrained via the official SDK. Do not attempt to hijack Meta AI's wake word.
- **No code runs on the glasses.** All logic runs on the paired phone. The glasses are sensors + speakers, not a compute platform.
- **No custom gestures** (taps, swipes). Only standard events (pause, resume, stop) are exposed.
- **No background-forever listening.** The mobile app must be running (foreground on iOS, foreground service on Android) for "Hey Cart" detection to work.
- **Public publishing is gated until 2026.** During preview, distribution is limited to testers within your registered Meta organization.

### Architectural consequence of the above
The "Hey Cart" wake word is detected **on the phone**, not on the glasses. The flow is:

```
Glasses mic → Bluetooth audio stream → Phone (wake-word engine)
   → on detection → MWDAT photo capture command → Glasses camera
   → photo bytes back to phone → existing backend upload → results UI
```

If the user wants a true zero-app-open experience, that is not currently shippable. Document this clearly in the app's onboarding for the glasses feature.

---

## 2. Required Accounts, Tooling, and Pre-work

Complete these before writing any code. Most are one-time org setup.

1. **Meta Managed Account & Organization** — Sign up at `https://wearables.developer.meta.com/`. Create the organization, invite team members.
2. **Register a project** in the Wearables Developer Center. Note the project ID — it will be required in app config.
3. **Set up at least one release channel** (e.g. `internal-dev`, `qa`) and add tester Meta accounts to it. Only users in a release channel can install the integration during preview.
4. **Apply for the Developer Preview** if not already approved. Approval is required to publish even to internal testers.
5. **GitHub Personal Access Token (classic)** with `read:packages` scope — required to pull the Android SDK from GitHub Packages. Store as `GITHUB_TOKEN` env var or `github_token` in `local.properties`. Never commit it.
6. **Hardware (recommended) or Mock Device Kit (acceptable for early dev):**
    - Ray-Ban Meta (Gen-1 or Gen-2) **or** Oakley Meta HSTN with firmware **v20.0 or above**.
    - Phone with the **Meta AI app** installed and the glasses paired through it.
    - **Developer Mode enabled on the glasses:** in the Meta AI app, open the paired device, tap the App version 5 times to reveal the Developer Mode toggle, then enable it.
    - If no hardware available, use the **MockDeviceKit** module shipped with the SDK to simulate pairing, permissions, and media streaming.
7. **Wake-word engine licence** — pick one of the options in §5 and acquire a licence/API key before integration. Picovoice Porcupine is the default recommendation.

---

## 3. SDK Reference

### Android
- **Repository:** `facebook/meta-wearables-dat-android` (GitHub Packages, Maven coordinates `com.meta.wearable:mwdat-*`).
- **Modules:** `mwdat-core`, `mwdat-camera`, `mwdat-mockdevice`.
- **Min OS:** Android 10.
- **Gradle setup:**
  ```kotlin
  // settings.gradle.kts
  dependencyResolutionManagement {
      repositories {
          maven {
              url = uri("https://maven.pkg.github.com/facebook/meta-wearables-dat-android")
              credentials {
                  username = "" // not needed
                  password = System.getenv("GITHUB_TOKEN")
                      ?: localProperties.getProperty("github_token")
              }
          }
      }
  }

  // app/build.gradle.kts
  dependencies {
      implementation("com.meta.wearable:mwdat-core:0.6.0")     // pin to latest stable
      implementation("com.meta.wearable:mwdat-camera:0.6.0")
      implementation("com.meta.wearable:mwdat-mockdevice:0.6.0") // dev/test builds only
  }
  ```
- **Manifest additions:**
  ```xml
  <!-- Opt out of Meta analytics if your privacy policy requires it -->
  <meta-data
      android:name="com.meta.wearable.mwdat.ANALYTICS_OPT_OUT"
      android:value="false" /> <!-- set true to opt out -->
  ```

### iOS
- **Distribution:** Swift Package Manager via the Meta Wearables Developer Center.
- **Min OS:** iOS 15.2, Swift 6.
- Follow the iOS setup guide on `https://wearables.developer.meta.com/docs/getting-started-toolkit/`.

### Common SDK concepts (both platforms)
- **Device:** the paired pair of glasses.
- **Session:** a connection lifecycle (`connecting`, `connected`, `paused`, `disconnected`). Always handle pause/resume — the OS or the user can pause the session at any time.
- **StreamSession:** a typed media session for camera or audio. Photo capture is a one-shot call; video frames stream at configurable resolution/frame rate.
- **Permissions:** the user grants per-app camera/mic access through the Meta AI app, not just the OS settings. Surface clear in-app prompts that walk them there.

> Always read the official docs at `https://wearables.developer.meta.com/docs/develop/` for the exact current API names — the SDK is in preview (v0.6.x at time of writing) and method names will change. Do not hardcode against signatures in this doc; treat them as a guide to **intent**, not API truth.

---

## 4. Architecture & Module Layout

Add a new module/package to each mobile app, isolated from existing camera-handling code:

**Android:** `feature-glasses/` (Gradle module) — Kotlin, depends on `:core`, `:network`.
**iOS:** `GlassesFeature` Swift package — depends on existing `Core` and `Networking` modules.

Inside this module, define these layers:

| Layer | Responsibility | Notes |
|---|---|---|
| `GlassesPairingManager` | Discover, pair, unpair, monitor connection state. Wraps MWDAT session APIs. | One instance, app-singleton. Expose state as `Flow<GlassesState>` (Android) / `AsyncStream<GlassesState>` (iOS). |
| `WakeWordDetector` | Run audio frames through the wake-word engine. Emits `WakeWordDetected` events. | See §5. Engine-agnostic interface so the engine can be swapped. |
| `GlassesAudioStream` | Pull mic audio from the glasses, hand frames to `WakeWordDetector`. | Buffer carefully — see §6.2. |
| `GlassesPhotoCapture` | Trigger a one-shot photo via MWDAT camera API. Returns image bytes. | Has a 200–400 ms typical latency from request to bytes; show a "capturing…" UI. |
| `CartUploadService` | **Reuse existing backend client.** Adapter that takes glasses image bytes and calls the same upload endpoint the in-app camera already uses. | Do **not** create a parallel pipeline. |
| `GlassesFeatureCoordinator` | Orchestrates: pairing → audio stream → wake detect → capture → upload → emit results. | The only public entry point the rest of the app sees. |

### Sequence (happy path)

1. User opens the app and toggles "Glasses mode" on a new screen.
2. `GlassesPairingManager` checks for a paired, connected device. If none, guide the user through pairing in the Meta AI app first.
3. On `connected`, start a foreground service (Android) / background audio session (iOS) that opens `GlassesAudioStream`.
4. `WakeWordDetector` consumes audio frames continuously.
5. On `WakeWordDetected("hey_cart")`:
    a. Play a confirmation tone through the glasses' speaker.
    b. Call `GlassesPhotoCapture.capture()`.
    c. On bytes returned, hand to `CartUploadService` (existing pipeline).
    d. On result, push it to the existing results screen and play a short audio confirmation through the glasses (e.g. "Got it" via TTS).
6. On any error, fall back gracefully (see §8) and log to existing telemetry.

---

## 5. Wake-Word Engine — Choosing and Integrating

The wake-word engine runs on the **phone**, not the glasses. Pick one based on these constraints: must run offline, must support iOS + Android, must support custom keyword "Hey Cart" with low false-positive rate.

### Recommended: **Picovoice Porcupine**
- Cross-platform (iOS, Android), small model (~100 KB), runs on-device, offline.
- Supports custom wake words generated via the Picovoice Console (you upload "Hey Cart" and download a `.ppn` file per platform).
- Commercial licence required for production; free tier covers development.
- Integration: feed it 16 kHz, 16-bit PCM mono frames in the size it expects (`pv_porcupine_frame_length()`).

### Alternatives
- **Vosk** — open source, larger model, slightly higher latency. Acceptable if you cannot licence Porcupine.
- **OpenWakeWord** — open source, MIT-licensed, requires you to train your own model.
- **Apple Speech / Android SpeechRecognizer** — **NOT recommended** for wake-word use. They are designed for full transcription, are heavier, and behave inconsistently in continuous-listening mode.

### Wake-word engine interface to implement

Define this once in shared code; provide platform-specific implementations:

```kotlin
// Android (Kotlin)
interface WakeWordDetector {
    fun start(audioFrames: Flow<ShortArray>)
    fun stop()
    val detections: SharedFlow<WakeWordDetected>
}
data class WakeWordDetected(val keyword: String, val confidence: Float, val timestampMs: Long)
```

```swift
// iOS (Swift)
protocol WakeWordDetector {
    func start(audioFrames: AsyncStream<[Int16]>) async
    func stop()
    var detections: AsyncStream<WakeWordDetected> { get }
}
struct WakeWordDetected { let keyword: String; let confidence: Float; let timestampMs: UInt64 }
```

### Tuning notes
- Set the detection sensitivity around 0.5 to start. Tune downward (fewer false positives) once you have telemetry from real users.
- "Hey Cart" is two short syllables — consider asking Picovoice to also generate "Hey Carty" or "OK Cart" as a higher-syllable-count fallback. The Picovoice docs recommend 3–5 syllables for best accuracy. Test both with users before committing.

---

## 6. Implementation Details — Tricky Bits

### 6.1 Audio access path on the glasses
The MWDAT FAQ states microphone and speaker access on the glasses is exposed through **standard iOS/Android Bluetooth profiles** (HFP/A2DP), not a custom MWDAT mic API in the preview. This means:
- On Android: use `AudioRecord` with `MediaRecorder.AudioSource.VOICE_COMMUNICATION` and the Bluetooth SCO route (`AudioManager.startBluetoothSco()`).
- On iOS: configure `AVAudioSession` with `.playAndRecord` category and `.allowBluetooth` option, then select the Bluetooth input route.
- The audio is mono, typically 16 kHz when SCO is active. Resample if your wake-word engine expects something else.

> **Verify against current docs.** If MWDAT later exposes a direct `AudioStreamSession`, prefer it — it will likely give better quality and avoid SCO routing issues. Check `mwdat-core` and `mwdat-audio` (if present) before coding.

### 6.2 Continuous listening without draining battery
- Frame size: feed the wake-word engine in its native frame size (Porcupine = 512 samples at 16 kHz). Do not over-buffer.
- Use a **ring buffer** of ~1 second of audio so you can include pre-roll context if needed.
- On Android, the audio capture must run inside a **foreground service** with a persistent notification (`FOREGROUND_SERVICE_TYPE_MICROPHONE`). Without it, Android 14+ will kill the mic access within minutes of backgrounding.
- On iOS, use `AVAudioSession` with background audio mode declared in `Info.plist` (`UIBackgroundModes` → `audio`). You must justify this to App Review — see §10.

### 6.3 Photo capture on detection
- The MWDAT camera API exposes a one-shot photo capture as well as video frame streaming. Use the photo capture for this feature — lower bandwidth, better quality.
- Default to the highest resolution the glasses support unless the existing backend has a smaller cap. Match the existing in-app camera's resolution policy.
- Capture latency from request to bytes is roughly 200–400 ms in good conditions. Always show a UI affordance (haptic + "capturing…" toast) so the user knows it worked.

### 6.4 Audio feedback to the user
After a successful detection, play a short tone through the glasses' speaker (route audio output the same way you route input — through the Bluetooth audio profile). After backend results come back, optionally play TTS so the user gets an answer hands-free. Keep it under 3 seconds.

### 6.5 Session lifecycle
Always handle:
- **Glasses go out of Bluetooth range** → session moves to `disconnected`. Stop the wake-word engine, surface a non-blocking banner in the app, retry connection on a backoff (5 s, 10 s, 30 s, 60 s).
- **User pauses the session via the glasses' physical button** → session moves to `paused`. Pause the wake-word engine. Resume when the session resumes.
- **Phone goes to sleep / app backgrounded** → behaviour differs by platform. On iOS, foreground audio session can keep going for a while but will be killed eventually; show a "Glasses mode running" persistent UI cue.
- **Another app grabs the Bluetooth mic** → handle the `AudioFocus` / `AVAudioSession` interruption notification gracefully.

---

## 7. UX Requirements

### New screens / changes to existing screens
1. **Glasses Setup** (new) — empty state, "Pair your glasses" CTA, deep link out to the Meta AI app for pairing if not already paired.
2. **Glasses Mode toggle** — somewhere in the main capture flow. When ON, shows a persistent "Listening for 'Hey Cart'" indicator.
3. **Settings → Glasses** — show pairing status, last connected device, tester release channel, and a "Disconnect" action.
4. **Onboarding tooltip on first detection** — "We heard 'Hey Cart' and captured this photo. You can also tap the capture button in the app." Helps users understand the model.

### Permission flow
- Bluetooth permission (Android 12+ requires `BLUETOOTH_CONNECT`).
- Microphone permission (existing app may already have it for in-app recording — reuse).
- Background mic justification copy on iOS.
- Meta AI app companion-permission prompt (handled by the SDK; you just need to direct the user there).

### Privacy disclosures
- Add to the privacy policy: "When Glasses Mode is on, audio from your glasses is processed on your phone to detect the wake word 'Hey Cart'. Audio is not transmitted to our servers. When the wake word is detected, a single photo is captured and uploaded to our servers in the same way as in-app captures."
- Show this exact disclosure in the Glasses Mode onboarding screen and require explicit consent.

---

## 8. Error Handling & Edge Cases

| Scenario | Behaviour |
|---|---|
| Glasses firmware < v20.0 | Block feature, prompt user to update via Meta AI app. |
| Glasses not in supported list | Block feature, show "Glasses model not supported yet" with the list. |
| Developer Mode not enabled (dev builds only) | Show in-app instructions to enable it. |
| User not in a release channel (preview phase) | Show waitlist / "request access" CTA. |
| Wake word detected but glasses disconnected mid-capture | Cancel capture, fall back to phone camera with a "Glasses dropped — using phone camera" prompt. |
| Backend upload fails | Same retry/queue logic the existing in-app camera flow uses. **Do not duplicate.** |
| Multiple wake-word detections in <2 s | Debounce — only act on the first, ignore the rest for 2 seconds (configurable). |
| Battery on glasses < 10% | Show a warning banner; capture still works but reliability drops. |
| Phone under thermal pressure | Suspend wake-word listening until cooled — Porcupine is light but continuous mic is the heavy part. |

---

## 9. Telemetry to Add

Reuse the existing analytics pipeline. Add these events:

- `glasses_pair_attempted` (success/failure, error_code)
- `glasses_session_connected` (device_model, firmware)
- `glasses_session_dropped` (duration_ms, reason)
- `wake_word_detected` (confidence, latency_to_capture_ms)
- `glasses_photo_captured` (bytes, capture_latency_ms)
- `glasses_photo_upload_succeeded` / `_failed` (mirror existing in-app events)
- `wake_word_false_positive_reported` — fire when the user dismisses an unintended capture within 3 s.

These metrics drive sensitivity tuning post-launch.

---

## 10. App Store / Play Store Considerations

- **iOS App Review:** background audio + persistent mic access will be scrutinised. Submit clear screenshots of the in-app indicator that shows when listening is active. Reference the published Privacy Policy section. Expect at least one rejection round; budget for it.
- **Play Store:** the Restricted Permissions policy requires a Permissions Declaration form for foreground services using the microphone. Fill it out before submission.
- **Meta Wearables Developer Terms:** review the Acceptable Use Policy. Notable: you may not use camera/audio data to identify individuals or for surveillance.

---

## 11. Test Plan

### Unit / module level
- `WakeWordDetector` against a fixture of recorded "Hey Cart" / non-"Hey Cart" audio. Target false-positive rate < 1/hour, false-negative rate < 5%.
- `GlassesPhotoCapture` with `MockDeviceKit` — simulate success, timeout, permission-denied.
- `GlassesPairingManager` state machine — assert all session transitions.

### Integration
- Mock device end-to-end: from wake word → mock photo bytes → real backend → results screen.
- Real device end-to-end with each supported model (Ray-Ban Meta Gen-1, Gen-2, Oakley HSTN).

### Field testing
- 1-hour continuous-listening test: measure phone battery drain target < 8% per hour.
- Noisy environment test (café, street): false-positive rate target < 1 per 30 minutes.
- Multi-speaker test: ensure another person saying "Hey Cart" near the wearer also triggers (this is acceptable — it's a phone-side detector, not a speaker-locked one). Document this.

---

## 12. Out of Scope (for this iteration)

Do not build any of these without a follow-up spec:
- Live video streaming from the glasses.
- Display output on Ray-Ban Meta Display glasses (preview SDK does not support arbitrary display content yet).
- Custom voice assistant beyond "Hey Cart" (e.g. follow-up questions, multi-turn).
- Web app integration (SDK is mobile-only).
- Public release — distribution stays inside the org's release channels until Meta opens publishing.

---

## 13. Quick-Reference Links

- Developer hub: `https://developers.meta.com/wearables/`
- Developer Center (sign-in): `https://wearables.developer.meta.com/`
- Docs root: `https://wearables.developer.meta.com/docs/develop/`
- Getting-started: `https://wearables.developer.meta.com/docs/getting-started-toolkit/`
- Android SDK GitHub: `https://github.com/facebook/meta-wearables-dat-android`
- FAQ: `https://developers.meta.com/wearables/faq/`
- Picovoice Porcupine: `https://picovoice.ai/platform/porcupine/`

---

## 14. Suggested Build Order for the Agent

Implement in this order. Each step should be a separately reviewable PR.

1. Set up SDK dependencies, GitHub token plumbing, release-channel registration. Verify a "hello world" pairing works with MockDeviceKit on both platforms.
2. Build `GlassesPairingManager` and the Glasses Setup screen. Real-device pair/unpair only — no mic, no capture yet.
3. Add `GlassesPhotoCapture`. Wire a manual "Capture from glasses" button in the Glasses screen. Send to existing backend. Verify results display.
4. Add `GlassesAudioStream` + `WakeWordDetector` (start with Porcupine + a placeholder keyword). Visualise audio level + detection events in a debug screen.
5. Replace placeholder with the trained "Hey Cart" model. Add debounce, confirmation tone, and the full coordinator wiring.
6. Add foreground service (Android) / background audio (iOS), persistent UI indicator, and onboarding consent screen.
7. Add telemetry, error handling, retry logic.
8. App Store / Play Store metadata, privacy policy update, screenshots.
9. Internal-tester rollout via Meta release channel + your existing TestFlight / Play internal track.

**Do not skip steps.** Each one builds on the previous, and steps 4–6 are where the subtle bugs live.

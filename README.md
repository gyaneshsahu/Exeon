# Exeon Android Foundation

Exeon is an Android-first floating fact-check assistant. This repository currently contains the Android foundation plus Milestone 2 screen capture and OCR.

## Milestone 1 Scope

- Native Android app in Kotlin and Jetpack Compose
- Onboarding screen
- Home screen with `Start Verification Mode`
- Overlay permission flow for `SYSTEM_ALERT_WINDOW`
- Foreground Verification Mode service with notification actions
- Tiny glassy draggable overlay bubble
- Placeholder `Fact Check` result card
- Close and Stop Verification Mode actions

## Milestone 2 Scope

- User-triggered MediaProjection permission flow
- One-frame visible screen capture after bubble tap
- On-device ML Kit Text Recognition
- Loading state: `Reading visible text...`
- Extracted visible text in the `Fact Check` result card
- No-text fallback: `No visible text found.`
- Capture failure fallback: `Exeon could not capture this screen.`
- Transient in-memory frame processing only

## Not Included Yet

- Backend
- Database
- Login
- Monetization
- AI
- Audio capture
- Speech-to-text
- AccessibilityService
- Usage Access permission
- Screenshot storage or upload

## Run In Android Studio

1. Open this folder in Android Studio.
2. Let Gradle sync.
3. Select the `app` run configuration.
4. Run on a real Android device.

## Test On A Phone

1. Complete onboarding.
2. Tap `Start Verification Mode`.
3. Grant display-over-other-apps permission.
4. Return to Exeon and start Verification Mode again if needed.
5. Drag the bubble over another app.
6. Tap the bubble.
7. Accept the one-time screen capture explanation if shown.
8. Grant Android screen capture permission.
9. Confirm the card shows extracted visible text, `No visible text found.`, or `Exeon could not capture this screen.`
10. Close the card or stop Verification Mode.

## Next Milestone

Milestone 3 should add audio capture and speech-to-text where supported, while keeping visible text flow working when audio is unavailable.

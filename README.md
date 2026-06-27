# Exeon Android Foundation

Exeon is an Android-first floating fact-check assistant. This repository currently contains Milestone 1 only: the Android foundation for a user-controlled floating verification bubble.

## Milestone 1 Scope

- Native Android app in Kotlin and Jetpack Compose
- Onboarding screen
- Home screen with `Start Verification Mode`
- Overlay permission flow for `SYSTEM_ALERT_WINDOW`
- Foreground Verification Mode service with notification actions
- Tiny glassy draggable overlay bubble
- Placeholder `Fact Check` result card
- Close and Stop Verification Mode actions

## Not Included Yet

- Backend
- Database
- Login
- Monetization
- AI
- OCR
- Audio capture
- Speech-to-text
- MediaProjection screen capture
- AccessibilityService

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
6. Tap the bubble to show the placeholder result card.
7. Close the card or stop Verification Mode.

## Next Milestone

Milestone 2 should add user-triggered MediaProjection screen capture, OCR for visible text, extracted text display in the result card, and capture failure states.

# NovaTapAndroid

Native Kotlin Android prototype for a user-controlled auto-tap overlay.

## Implemented

- Native Android app scaffold using Kotlin and Gradle.
- Accessibility service with two separate draggable circular overlay controls.
- Blue circle: random tap coordinates are sampled within this circular area only.
- Green circle: press and hold to start; release or touch cancellation stops scheduling.
- Independent diameter sliders for the tap area (80–400 px) and hold control (64–184 px).
- Fixed white circular borders and a horizontal transparency slider (0–90% transparent fill).
- Adjustable tap rate from 1 to 20 taps/second, defaulting to 7 taps/second (about 143 ms between taps).
- Optional randomized timing (±30%) around the selected rate.
- Avoids choosing the exact same consecutive floating-point coordinate.
- Visible accessibility overlay; no stealth or detection-evasion behavior.

## Build

Open the repository in Android Studio, allow Gradle sync, then build the app debug variant.

## Setup

1. Install and open NovaTap.
2. Set the tap rate (default 7 taps/second), random mode, transparency, and the two circle diameters.
3. Open Android Accessibility Settings and enable NovaTap.
4. Return to the app and choose **Show floating controls**.
5. Drag the blue circle to define the allowed tap region.
6. Drag and hold the green circle to run. Release it to stop.

## Known Android limitation

Accessibility gesture dispatch is asynchronous and may cancel or interfere with other in-progress gestures, depending on Android version and device. Repeated dispatched taps can conflict with a simultaneous press-and-hold overlay interaction. The selected taps-per-second value is a target, not a guaranteed rate; Android scheduling and gesture dispatch impose practical limits. Test only in apps where automation is permitted.

## Not yet production-ready

The repository has not yet been built or tested on a physical device. Remaining work includes persistence of overlay positions, a more robust service lifecycle, visible run-state/error reporting, edge-case testing, and device-specific validation. The APK has not been generated.


## Automatic APK build

Every push to `main`, and every manual workflow dispatch, starts the GitHub Actions workflow **Build NovaTap APK**. When the job succeeds, download the `NovaTap-debug-apk` artifact from the workflow run. This is a debug APK, not a Play Store release. The first workflow run has not yet been verified.

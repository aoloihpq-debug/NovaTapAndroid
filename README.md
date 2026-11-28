# NovaTapAndroid

An Android auto-tap utility prototype with a gaming-oriented floating overlay.

## Planned features

- Two independently draggable circular overlay regions.
- Independent region-size controls.
- Configurable fixed tap interval (1–1000 ms) and randomized interval mode.
- Region 1 constrains tap coordinates; taps must remain inside the selected region.
- Region 2 acts as a press-and-hold activation control; releasing it requests an immediate stop.
- Start/stop state and safeguards for cancellation and permission loss.

## Android implementation notes

The implementation is intended to use Android AccessibilityService gesture dispatch and an accessibility overlay, with explicit user-granted permissions. It will not hide its operation or attempt to evade detection.

Android may cancel an in-progress accessibility gesture when another gesture is dispatched. Consequently, simultaneous press-and-hold activation and repeated dispatched taps may vary by Android version and device. A configured 1 ms interval is a requested minimum delay, not a guarantee of 1000 taps per second; actual dispatch is constrained by Android scheduling and gesture handling.

## Status

Project scaffold and implementation are pending.

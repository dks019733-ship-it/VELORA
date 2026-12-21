# VELORA Performance & Motion Standard

**Status:** Engineering requirement and implementation baseline  
**Scope:** Android application UI, scrolling, navigation, player surfaces, artwork and background work  
**Repository:** `dks019733-ship-it/VELORA`

## Objective

Scrolling and touch-driven motion must remain responsive and visually continuous across low-, mid- and high-tier Android devices. Performance work must protect audio playback and the existing player interaction model. Do not remove useful motion merely to hide jank.

This document defines targets and verification requirements. Targets are not claims that current builds or devices have passed them.

## Existing implementation to preserve

The initial source review found several useful patterns already in place:

- Home and shelf pages use lazy lists/grids rather than eagerly composing every item.
- Home uses `derivedStateOf` for scroll-derived page indicators and other state.
- Home has a `PausedWhileScrolling` boundary and artwork-motion locals; preserve and understand this behavior before changing animation scheduling.
- PlayerPanel uses derived state and graphics-layer transforms for its dock transition.
- GlassNavBar and MiniPlayer already use Compose animation primitives and graphics-layer transforms.
- Home's feed ordering keeps already placed shelves stable while additional pages arrive, reducing content jumps.

These areas must not be rewritten without profiling evidence and regression tests.

## Frame-time budgets

Use the active display refresh rate as the budget:

| Refresh rate | Frame budget |
| --- | ---: |
| 60 Hz | 16.67 ms |
| 90 Hz | 11.11 ms |
| 120 Hz | 8.33 ms |

Measure frame-time distribution and jank, not only average FPS. Report P50/P90/P95 frame time, missed-frame/jank percentage, and long-frame count for repeatable scenarios. A device that cannot sustain its native refresh rate should still receive stable, correctly paced motion without blocking touch input.

## Runtime behavior requirements

### Scrolling and gestures
- No synchronous disk, network, database, image decode, or expensive parsing work on the main thread.
- Keep lazy-list item keys stable and provide content types for heterogeneous lists where applicable.
- Avoid reading rapidly changing scroll state high in the composition tree; use derived state or draw/layout phases where appropriate.
- Preserve scroll position when content is appended or refreshed unless the product interaction explicitly requests a reset.
- Drag-driven surfaces must follow pointer deltas without avoidable animation lag.

### Animation
- Prefer transform/alpha updates in draw or graphics layers when layout does not need to change.
- Do not run decorative infinite animations while their content is off-screen, the app is backgrounded, or the device is in a constrained thermal state.
- Pause or simplify non-essential artwork animation during high-velocity scrolling.
- Respect system animator scale and reduced-motion/accessibility preferences.
- Avoid stacking multiple blur, shadow, clipping, and offscreen compositing passes without measurement.

### Images and memory
- Decode artwork close to its rendered size; avoid retaining oversized decoded bitmaps.
- Reuse image requests and cache results; avoid repeated identical requests during recomposition.
- Verify cache bounds and memory behavior on low-RAM devices.
- Release screen-specific image/animation work when the screen leaves composition.

### Audio and lifecycle
- Audio playback must not depend on the UI render loop.
- UI effects must stop or suspend when not visible; resuming must not restart playback or lose player state.
- Backgrounding, screen-off, process recreation, and returning to the player must be tested.
- Thermal and battery constraints may reduce decorative effects, never core playback controls.

## Device adaptation

Select visual quality from measured runtime capability and current conditions, not RAM size alone. Use conservative defaults, observe frame-time/thermal pressure, and step quality down gradually. Provide a static-art fallback if a device cannot render the effect reliably. Avoid frequent quality oscillation by applying hysteresis/cooldowns.

## Required profiling scenarios

1. Cold launch, warm launch, and navigation between primary tabs.
2. Fast fling and slow drag through Home with artwork, video thumbnails, and large lists.
3. Horizontal shelf paging while music is playing.
4. Open, drag, dismiss, and reopen the full PlayerPanel repeatedly.
5. MiniPlayer and GlassNavBar transitions while the queue changes.
6. Artwork loading while scrolling and while playback continues.
7. Background/foreground, screen off/on, and process recreation.
8. Sustained playback and scrolling on low-tier hardware to observe memory and thermal throttling.

For each scenario, record device model, Android version, display refresh rate, build variant, test duration, frame-time/jank metrics, memory, CPU/GPU/thermal observations, and any audio underruns or ANRs.

## Acceptance gates

- No reproducible crash, ANR, memory leak, or audio interruption introduced by UI motion.
- No visible content jump caused by unstable lazy-list identity or asynchronous feed updates.
- P95 frame time should meet the active refresh-rate budget in the supported reference scenarios where hardware headroom permits; report exceptions rather than hiding them.
- On constrained devices, adaptive quality or static fallback must preserve responsive scrolling and touch interaction.
- No performance claim is marked passed without a repeatable device/emulator trace or automated test result.
- Run regression tests for Home, navigation, MiniPlayer, PlayerPanel, queue changes, and playback after each relevant change.

## Implementation sequence

1. Capture a baseline with Android Studio System Trace / JankStats or Macrobenchmark on representative low-, mid-, and high-tier devices.
2. Attribute jank to main-thread work, recomposition, layout, image decoding, GPU overdraw/effects, or scheduling before editing code.
3. Fix the highest-impact root cause with the smallest scoped change.
4. Re-run the same scenario and compare frame-time distributions and memory/thermal behavior.
5. Keep the change only if it improves the measured result without regressions.
6. Record device coverage, traces, results, and known limitations in the engineering handoff.

## Current verification status

- Source inspection only for the initial baseline.
- No successful Android build, Macrobenchmark run, System Trace, physical-device profiling, or low-tier device validation was performed as part of this initial standardization.
- Therefore the current app is **not yet certified** against these performance acceptance gates.

# VELORA UI Direction

## Goal

Refresh the existing Android application into a distinct VELORA visual identity while preserving the upstream-derived playback, data, navigation, and library behavior.

## Design principles

- Dark graphite rather than pure black as the primary dark canvas.
- Restrained silver/neutral surfaces; the user's selected accent remains configurable.
- Editorial hierarchy: clear page title, quieter metadata, consistent section rhythm.
- Artwork remains the dominant visual material; use rounded surfaces with consistent geometry.
- Motion is purposeful and subordinate to playback controls and content.
- Prefer native Compose components and existing app state over web views or duplicated UI state.
- Respect reduced-motion settings and avoid always-running decorative animation.

## Reference interpretation

The supplied HTML is a visual reference, not an implementation source. Its useful direction includes the dark luxury palette, artwork-led Now Playing, compact player concepts, and careful safe-area spacing.

The following are deliberately not ported as-is:
- Web-only Tailwind/DOM layout and simulated playback.
- Canvas rain, heavy film-grain overlays, and continuous high-cost ambient effects.
- iOS-only Dynamic Island assumptions that do not map to Android platform behavior.

## Current implementation slice

- Refined the dark Material color scheme toward graphite/charcoal while retaining the existing configurable accent pipeline.
- Increased Home section rhythm slightly and tightened title tracking.
- Refined the Home hero artwork corner geometry while preserving existing click, long-press, cover-flight, and playback-state behavior.

## Next implementation slices

1. Audit and redesign Now Playing using the existing PlayerPanel, PlayerDock, Media3 state, and artwork pipeline.
2. Refine search, library, playlist, and queue surfaces using existing navigation and repositories.
3. Review compact player and Android overlay behavior independently; keep the overlay opt-in and permission-aware.
4. Validate light theme, large font scale, narrow devices, tablets/foldables, and reduced-motion behavior.

## Quality gates

- No playback engine or data-layer replacement as part of a visual-only change.
- No new network dependency for UI effects.
- No animation that runs continuously while off-screen or while the user has reduced motion enabled.
- Verify Compose compilation, existing tests, navigation, playback controls, and representative device sizes before merging.
- Keep this work on a feature branch until CI and device QA pass.

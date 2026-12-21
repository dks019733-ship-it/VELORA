# VELORA UI/UX Modernization

## Scope

This work applies only to `dks019733-ship-it/VELORA`. Do not modify, push to, or create changes in any upstream or third-party repository.

VELORA is a continuation of the existing Android music player codebase. Preserve working playback, queue, lyrics, library, downloads, updater, accessibility, and navigation behavior unless a verified defect requires a change.

## Product direction

- Product: Premium Music Player
- Visual language: dark luxury, near-black and charcoal surfaces, restrained metallic silver accents
- Layout: minimal, content-led, clear hierarchy, consistent spacing and touch targets
- Motion: restrained and purposeful; preserve gesture behavior and reduced-motion support
- Responsive behavior: phone portrait/landscape, tablets, foldables, and font/display scaling

## Implementation sequence

1. **Baseline audit** — inspect the current branch, app identity, theme, navigation, player surfaces, and existing tests before changing implementation.
2. **Design tokens** — centralize colors, surfaces, typography, spacing, radii, borders, and motion without breaking saved preferences or light mode.
3. **Now Playing** — make the player the flagship screen while preserving seek, queue, lyrics, output selection, shuffle, repeat, like, and mini-player/full-player transitions.
4. **Home and Library** — improve hierarchy, artwork presentation, metadata density, and empty/loading/error states.
5. **Search and Settings** — unify components, feedback, accessibility, and touch targets.
6. **Verification** — compile, run available tests, inspect diffs, and perform regression checks for playback and navigation.

## Engineering constraints

- Keep changes within this repository.
- Do not rewrite large orchestration files mechanically.
- Do not duplicate gesture detectors or move playback state unnecessarily.
- Avoid unnecessary recomposition in animation- and playback-sensitive components.
- Preserve application ID, signing continuity, and update compatibility unless a separately reviewed migration is approved.
- Do not remove or replace a required dependency simply to make configuration appear successful.
- Never commit credentials, signing keys, API secrets, or local configuration.

## Current known build constraint

The current Gradle settings require the private `private/applemusicblur` submodule. This project will not modify that external repository or bypass its access controls. Build verification must be reported as blocked until the dependency is available in the authorized build environment.

## Completion criteria

- Existing core features remain functional.
- No known critical/high severity regression.
- UI is checked at multiple screen sizes and font scales.
- Available unit/instrumentation tests and build tasks pass.
- Any blocked verification and known issues are explicitly documented.

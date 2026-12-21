# VELORA Engineering Audit

**Audit date:** 2026-12-21  
**Repository:** `dks019733-ship-it/VELORA`  
**Audited branch:** `main`  
**Audited revision:** `921ecaab61e694c599a890bb9133e05339cc1c25`

## Scope and working boundaries

- The VELORA repository is the only code repository in scope.
- The upstream Zenith repository and the private `zenith-applemusicblur` dependency are treated as external, read-only dependencies.
- Keep the existing Android application ID `com.zeux.zenith` unless a deliberate migration is approved. Changing it would break the normal in-place upgrade path.
- Preserve the existing GPL-3.0 license and upstream attribution.

## Verified repository state

- Default branch: `main`.
- Android project uses Kotlin/Gradle and includes `:app`, `:shared`, `:sharedUi`, and the required private `:applemusicblur` module.
- `settings.gradle.kts` intentionally fails configuration when `private/applemusicblur/build.gradle.kts` is absent. Do not remove this guard or replace the dependency with an empty placeholder.
- `.gitmodules` points to the external private repository `rezapranata089-bit/zenith-applemusicblur`.
- The APK workflow checks out the private submodule using `PRIVATE_MODULE_TOKEN` when configured. In the latest inspected run, the Checkout step completed successfully.
- The Android package identity remains `com.zeux.zenith`; internal Kotlin package names and Android resource/theme names still include Zenith identifiers. These should not be renamed mechanically.

## CI status and release blocker

Latest inspected workflow run:

- Run: [#23](https://github.com/dks019733-ship-it/VELORA/actions/runs/50735003002)
- Commit: `921ecaab61e694c599a890bb9133e05339cc1c25`
- Result: **failed**
- Failed step: `Siapkan keystore`
- The workflow stopped before Rust setup and before Gradle assembled an APK.

The workflow requires the established Android signing keystore through GitHub Actions secrets:

- `KEYSTORE_BASE64`
- `KEYSTORE_PASSWORD`
- `KEY_ALIAS`
- Optional `KEY_PASSWORD`

Do not generate a replacement signing key or distribute an APK signed with a different key as an update. Confirm the original signing identity before configuring the secrets. Never commit keystores or secret values.

The build workflow currently uploads R8 mapping files as VELORA Actions artifacts and does not push mapping files to the upstream repository.

## Existing web/backend footprint requiring ownership review

The repository contains `canvas-web/`, an existing web application that is still branded **Zenith Canvas** in its HTML title and CSS (including a pink accent). Its Firebase configuration points to project `zenith-canvas-17133`.

The web application's Content Security Policy and API code reference the Supabase host `ljckgisqhlypvszlckvf.supabase.co`. This is not the Supabase project URL supplied for the current VELORA work (`giitntezcaimotgntlws`).

This is a configuration discrepancy to resolve before changing web/backend behavior. Do not silently replace the existing Firebase project, Supabase host, database, auth configuration, or production secrets. First establish whether `canvas-web` is an active Zenith Canvas service, a VELORA dependency, or a legacy tool that should remain isolated.

## Supabase access status

The connected Supabase integration currently lists projects `teacher-ai-system` and `qrai`, but does not list `giitntezcaimotgntlws`. A direct project lookup for that reference returned a permission-denied response.

This is an integration-access limitation, not proof that the user's Supabase project is disconnected from VELORA. No database schema changes have been made. Reconnect or authorize the correct Supabase account/integration before inspecting or modifying that project.

## Remote configuration / admin dashboard

No VELORA-specific Supabase remote-config implementation or VELORA admin dashboard was verified during this audit. The existing `canvas-web` application must not be assumed to be the approved VELORA admin dashboard.

Recommended implementation sequence after backend access is restored:

1. Confirm the canonical Supabase project and existing schema.
2. Design a versioned remote configuration model with validation, publish history, rollback, and offline client cache.
3. Define admin authentication and role-based authorization; enable RLS on all exposed tables.
4. Implement the Android remote-config client with safe defaults and schema/version compatibility.
5. Build the admin dashboard against the same documented API and add audit logging.
6. Test publish, rollback, unauthorized access, malformed configuration, offline behavior, and backward compatibility.

Remote configuration may control content, artwork, theme tokens, and explicitly designed feature flags. Native Kotlin/Compose code, Android permissions, platform APIs, and dependency changes still require an APK update.

## Next actions

1. Confirm the original Android release keystore and configure its secrets securely in GitHub Actions.
2. Restore authorized access to Supabase project `giitntezcaimotgntlws` for the connected integration.
3. Determine the ownership and production status of the legacy `canvas-web` Firebase/Supabase configuration.
4. Only then implement the VELORA remote-config schema and admin dashboard.
5. Run a full build and test matrix before publishing any APK.

## Verification limitations

This audit was based on GitHub repository metadata, source files, and the latest visible Actions run. It did not include a successful local Gradle build, emulator/device testing, a live Supabase schema inspection, or production deployment verification. No claim of release readiness is made.

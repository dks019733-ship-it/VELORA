# VELORA Supabase backend

## Target project

- Supabase project: `VELORA`
- Project ref: `marnapwqhoevhirlbryb`
- Region: `ap-southeast-1`
- API URL: `https://marnapwqhoevhirlbryb.supabase.co`

Use this project only for VELORA music-app data. Existing teacher-system tables remain in place and are not part of this feature.

## Data model (created)

| Table | Purpose |
|---|---|
| `velora_profiles` | VELORA profile keyed to `auth.users.id` |
| `velora_user_settings` | Language and appearance preferences |
| `velora_library_items` | User-owned track metadata references |
| `velora_playlists` | User-owned playlists |
| `velora_playlist_tracks` | Ordered playlist entries, owner constrained to parent playlist |

The schema stores music metadata and provider IDs, not copyrighted audio files. Local audio remains on-device. Download/cache state and remote object storage are deliberately not modelled until the app's offline/cloud requirements are finalized.

## Security

- RLS is enabled on every `velora_*` table.
- Policies bind reads and writes to `(select auth.uid())`.
- Playlist entries have a composite foreign key to (playlist_id, user_id), preventing a user from inserting tracks into another user's playlist.
- No `anon` table privileges are granted.
- Never ship a Supabase secret/service-role key in the APK. Android may only use the project's publishable key.
- Do not use YouTube Music cookies as VELORA identity credentials. These are separate authentication domains.
- Authorization must use Supabase Auth identity, never editable user metadata.

## Android integration contract

The existing app currently has a separate encrypted YouTube Music cookie/session store (`AuthStore`). Do not repurpose or overwrite it. VELORA account authentication must use its own session store and must not affect playback or YouTube Music login.

Google sign-in is intended to authenticate a Google ID token with Supabase Auth, then use the returned Supabase access/refresh tokens for VELORA-owned data. The Android implementation must:
1. Obtain a Google ID token for the registered **Web OAuth client ID** using Android Credential Manager / Google Identity.
2. Exchange it with Supabase Auth using the supported ID-token flow.
3. Persist the Supabase session separately from YouTube Music cookies, encrypted at rest.
4. Refresh and revoke sessions using Supabase Auth; never log tokens.
5. Upsert `velora_profiles` and `velora_user_settings` only after a valid Supabase session exists.
6. Pass the Supabase access token to PostgREST; RLS remains the final ownership boundary.

The repository does not currently contain a VELORA Google Web OAuth client ID or Supabase publishable key configuration. These must be supplied as local/CI build configuration, not hard-coded. The Google provider also needs to be enabled in Supabase Auth with the Web client ID and client secret; the client secret stays in Supabase, never in Android.

## Required dashboard setup (not yet completed)

1. In Google Cloud Console, create/confirm an OAuth **Web application** client for Supabase Auth.
2. In Supabase Dashboard → Authentication → Providers → Google, enable Google and enter that Web client ID and client secret.
3. Configure the Supabase callback URI shown on that provider page in the Google OAuth client.
4. Add the app redirect URI to Supabase Auth URL Configuration once the Android callback scheme is implemented.
5. Add the public Web client ID and Supabase publishable key to local/CI secrets or public build config as appropriate. Never add the client secret or service-role key to the app.

## Verification status

- Database migration applied successfully to the VELORA project.
- All five new tables were observed with RLS enabled and expected columns/foreign keys.
- Direct SQL count check returned zero rows in all five new tables, as expected for a new schema.
- Supabase advisor run after migration reported no findings against the new tables. Existing project warnings remain for the legacy teacher function, password leak protection setting, and legacy teacher-table RLS policy performance.
- Android Google sign-in, token refresh, profile sync, and device QA are not implemented or verified by this database migration alone.

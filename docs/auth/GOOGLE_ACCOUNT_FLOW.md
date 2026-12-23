# VELORA Google Account and YouTube Music Session Flow

## Current implementation

The Android app currently has a YouTube Music-specific sign-in flow in `YtMusicLoginScreen`:

1. Google authentication is completed in the app's WebView.
2. The WebView is redirected to `music.youtube.com`.
3. VELORA reads the signed-in page's `ytcfg` identity and the YouTube Music cookie jar.
4. The captured cookie is validated and stored through the encrypted `AuthStore`.
5. Innertube requests continue to use the existing cookie/session scope.

The existing playback and Innertube authentication path must remain intact unless a replacement is proven against the actual Android implementation and tests.

## Changes in this PR

- A normal `SIGN_IN` no longer clears the WebView's Google cookies or forces `prompt=select_account`. It can reuse a Google session already present in that WebView.
- `ADD_ACCOUNT` is now an explicit mode. It clears the WebView's Google cookies and asks Google to show the account chooser, so adding another account remains intentional.
- `SWITCH_CHANNEL` continues to restore the selected account's saved cookies and opens YouTube Music's own channel picker.
- The account connection label is now provider-neutral ("Connect Google account" / "เชื่อมต่อบัญชี Google").
- Added unit coverage for the session-mode cookie policy.

## Important authentication boundary

VELORA's Supabase Auth session and YouTube Music's current Innertube session are different credentials:

- Supabase Auth uses a Google OAuth/OIDC authorization result and issues Supabase access/refresh tokens.
- The current YouTube Music implementation signs Innertube requests using YouTube session cookies (including a SAPISID-family cookie) and page-specific session context captured from `ytcfg`.

A Google ID token or Supabase access token must **not** be copied into the YouTube cookie field. They are not interchangeable. The current repository code does not establish that InnertubeX can use a Supabase or Google OAuth token in place of the captured YouTube cookie.

Native Google Credential Manager and the existing WebView also do not share a guaranteed cookie store. A successful native Google sign-in therefore does not automatically create a YouTube Music WebView session. Do not claim "one authentication prompt for both" until a supported token-based YouTube Music authentication path has been verified end-to-end.

Google OAuth authorization should use a supported system-browser / Credential Manager flow rather than embedding a Google OAuth authorization page in a WebView. Do not work around Google's embedded-user-agent restrictions.

## Next implementation steps

1. Implement the VELORA-owned Supabase Auth session on Android using the configured Google provider. Use Credential Manager or the supported system-browser PKCE flow, persist refresh tokens only in encrypted storage, and refresh/revoke sessions correctly.
2. Keep Supabase identity/session state separate from the YouTube Music cookie store.
3. At first connection, ask the user to connect YouTube Music if no valid YouTube session exists. Preserve that connection across app launches; never silently replace it with another account.
4. Show both statuses in one VELORA account surface: VELORA account and YouTube Music connection. Do not imply that one is authenticated merely because the other is.
5. Investigate whether the exact InnertubeX version in this repository supports a documented OAuth token mode. If it does, add focused tests and validate against private library operations before replacing cookie auth. If it does not, retain the existing cookie flow.
6. Validate sign-in, sign-out, token refresh, account switching, channel switching, expired/revoked sessions, offline startup, and regression of playback/library operations on an Android device.

## Validation status

- Source edits and a unit test were committed to the existing PR #8 branch.
- A build run started on an earlier commit was cancelled by the workflow's concurrency policy while later commits were being pushed.
- The latest commit has not yet been confirmed by a successful Android build or device-level OAuth test.
- PR #8 remains draft/open and must not be merged until build and QA pass.

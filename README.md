<div align="center">

<br/>

<img src=".github/assets/banner.svg" alt="VELORA — Premium Music Player" width="100%" />

<p><strong>A considered listening experience.</strong><br/>
A premium, minimalist Android music player built around focused listening, expressive artwork and thoughtful controls.</p>

<p>
<a href="https://github.com/dks019733-ship-it/VELORA/releases"><img src="https://img.shields.io/github/v/release/dks019733-ship-it/VELORA?style=flat-square&label=release&labelColor=101114&color=C8CDD7" alt="Latest release" /></a>
<a href="https://github.com/dks019733-ship-it/VELORA/actions/workflows/build-apk.yml"><img src="https://img.shields.io/github/actions/workflow/status/dks019733-ship-it/VELORA/build-apk.yml?branch=main&style=flat-square&label=build&labelColor=101114&color=C8CDD7" alt="Build status" /></a>
<a href="LICENSE"><img src="https://img.shields.io/github/license/dks019733-ship-it/VELORA?style=flat-square&labelColor=101114&color=C8CDD7" alt="License" /></a>
<img src="https://img.shields.io/badge/Android-8.0%2B-C8CDD7?style=flat-square&labelColor=101114" alt="Android 8.0+" />
</p>

<a href="https://github.com/dks019733-ship-it/VELORA/releases"><img src="https://img.shields.io/badge/GET%20VELORA-Download%20APKs-C8CDD7?style=for-the-badge&logo=android&logoColor=101114&labelColor=101114" alt="Download VELORA APK" /></a>

<p>
<a href="#download">Download</a> ·
<a href="#product-direction">Product</a> ·
<a href="#features">Features</a> ·
<a href="#development">Development</a> ·
<a href="#credits-and-license">Credits & License</a>
</p>

</div>

> [!IMPORTANT]
> **Build availability:** this repository does not have a published VELORA APK release yet. The Releases page will contain installable builds only after the VELORA build pipeline and its required private build dependency and signing configuration are available. Do not install an APK from an unrelated repository and assume it is an official VELORA build.

---

## Download

**[Open VELORA Releases](https://github.com/dks019733-ship-it/VELORA/releases)**

When a release is published:

1. Open the Releases page above.
2. Choose the latest non-draft VELORA release.
3. Download the APK matching your device. Most modern Android phones use **arm64-v8a**; use the universal APK if one is provided and you are unsure.
4. Open the downloaded APK. If Android asks, allow your browser or file manager to install unknown apps.
5. Review the package installer and confirm installation.

VELORA currently retains the existing Android application ID `com.zeux.zenith` to preserve the upgrade path from the existing codebase. A release must also be signed with the same established signing key to update an already-installed build. If Android reports a signature conflict, do not uninstall your existing app until you have confirmed your data is backed up and the release signing identity is correct.

### Current release status

- No public VELORA release has been published yet.
- APK installation and in-app update have not been verified on a physical device.
- The project requires an authorized checkout of its private `private/applemusicblur` build dependency.
- Production release publishing also requires the project's existing Android signing keystore to be configured securely in GitHub Actions.

---

## Product direction

VELORA is being developed as a **Premium Music Player**. Its visual direction is dark luxury: near-black and charcoal surfaces, restrained metallic-silver accents, deliberate typography, clear artwork presentation and purposeful motion.

The redesign is incremental. Existing playback, queue, lyrics, library, downloads, navigation, accessibility and update behavior should be preserved unless testing identifies a concrete defect.

## Screenshots

The screenshots previously stored in this repository show the older Zenith interface and are not presented here as current VELORA screens. Updated screenshots will be added after the redesigned app has been built and captured on supported Android devices. This avoids showing mockups or outdated screens as shipped functionality.

## Features

The inherited codebase includes functionality in these areas. Availability in a distributable VELORA build remains subject to dependency access and verification:

- Music discovery and playback
- Queue management and playback controls
- Lyrics and synchronized lyric presentation
- Local library and downloaded media
- Album artwork and artist/album browsing
- Equalizer and audio processing
- Playback preferences and interface customization

See the source tree and release notes for the implementation and verified scope of each release. Do not assume every integration is available in every build.

## Development

### Main repository

`https://github.com/dks019733-ship-it/VELORA`

The `main` branch is the primary integration branch.

### Build prerequisites

- Android Studio / Android SDK
- JDK 17
- Android NDK `27.0.12077973`
- CMake `3.22.1`
- Rust toolchain with `aarch64-linux-android` and `armv7-linux-androideabi` targets
- Authorized access to the private `private/applemusicblur` submodule
- Existing release signing keystore for production APKs

The private submodule is a required dependency in the current Gradle settings. Do not remove the dependency check or substitute an empty module to make configuration appear successful.

### CI / APK publishing

The [Build APK workflow](https://github.com/dks019733-ship-it/VELORA/actions/workflows/build-apk.yml) runs on pushes to `main`, version tags (`v*`) and manual dispatch. A successful push to `main` uploads a short-lived development APK artifact to that workflow run; it does not publish a public Release. A version tag builds the release APK variants and attaches them to a GitHub Release.

Repository maintainers must configure the required GitHub Actions secrets securely before expecting a successful build:

- `PRIVATE_MODULE_TOKEN` — read access to the required private submodule.
- `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, and optionally `KEY_PASSWORD` — the established Android release signing identity.

Never commit the keystore, passwords, access tokens or API secrets to the repository. A build without the established signing key must not be distributed as an update for an existing installation.

For a versioned release, publish a version tag such as `v1.0.0` only after the version, signing identity, build and device tests have been reviewed. The workflow also uploads the R8 mapping file as a VELORA Actions artifact; it does not write to any upstream repository.

## Compatibility and update identity

The existing Android application ID is retained as `com.zeux.zenith` for compatibility with the inherited installation. Internal Kotlin namespaces and dependency identifiers may still contain the original project name; they are not automatically user-facing branding and should not be renamed mechanically.

## Credits and license

VELORA is a continuation of the open-source Zenith codebase, which in turn builds on [BitChord](https://github.com/kushagrasinghx/BitChord). The original authors, upstream contributors and third-party libraries remain credited in the source and their respective license notices. Their work is not represented as VELORA-authored work.

This project retains the **GNU General Public License v3.0**. See [LICENSE](LICENSE) and the applicable third-party notices for redistribution requirements.

## Disclaimer

VELORA is an independent third-party music player and is not affiliated with or endorsed by YouTube, YouTube Music, Google or other media platforms. Access to third-party services may change, and users are responsible for complying with applicable terms and copyright laws.

# CloudStream × V7 Player integration — TIM repository

This branch is the dedicated working line for the PS4 media-player project in this repository.

- Repository: https://github.com/sultanxan222222-sudo/Tim
- Branch: `cloudstream-v7-ps4`
- Target: PS4 Pro, GoldHEN, system software 13.02
- Goal: preserve CloudStream's catalog/provider experience while using the existing native PS4 V7 Player playback engine.

## Current repository baseline

The current `main` branch is a browser-based PS4 game catalog prototype. Its root `index.html` contains the UI and styling; the README explicitly says it is not a native PS4 PKG. It does not currently contain the V7 native player source tree, CloudStream source tree, or a confirmed native PS4 build system.

This branch does not pretend that the web prototype is already a native application. The existing game-catalog behavior should be preserved only if it remains useful to the media project; do not overwrite or delete the current baseline.

## Upstream projects

- CloudStream: https://github.com/recloudstream/cloudstream
- Native PS4 player base (V7 / PS4-IPTV): https://github.com/realityofai32-stack/PS4-IPTV
- OpenOrbis PS4 toolchain: https://github.com/OpenOrbis/OpenOrbis-PS4-Toolchain

## Technical direction

Use the native PS4 player implementation as the playback foundation. Do not attempt to run Android Media3/ExoPlayer or Android `.cs3` DEX plugins directly on PS4.

Reuse from V7/PS4-IPTV after source and license audit:
- mpv playback engine and FFmpeg integration;
- native PS4 networking and HTTPS handling;
- playback controls, seek, audio/subtitle track selection;
- DualShock 4 input and TV-oriented native UI components;
- existing catalog/detail models and persistence where appropriate.

Adapt CloudStream concepts into native code:
- source/provider registry;
- search and catalog results;
- title details, seasons and episodes;
- favorites, history and resume position;
- provider configuration and error reporting.

Android CloudStream plugins cannot be loaded as-is. The first PS4-compatible provider interface must be native or declarative, with documented capabilities and legal sources only. Stremio-compatible add-ons can be considered where they return supported direct HTTP(S) streams; unsupported torrent, external-browser and header-dependent flows must be reported rather than silently treated as supported.

## Licensing

PS4-IPTV is GPL-3.0 according to its upstream repository. Before importing or modifying code:
1. copy and preserve its LICENSE and copyright notices;
2. preserve notices for bundled mpv, FFmpeg and other dependencies;
3. meet GPL-3.0 source-distribution obligations for any distributed derivative;
4. audit CloudStream and each provider/extension separately;
5. do not bundle unauthorized copyrighted catalogs or stream endpoints.

## Milestones

- [x] Create isolated development branch without changing `main`.
- [x] Record current repository baseline and honest platform status.
- [ ] Import or vendor the V7 native source and required licenses into this repository.
- [ ] Audit dependencies, build scripts, assets and PS4 toolchain compatibility.
- [ ] Establish a reproducible native PS4 baseline build before feature changes.
- [ ] Replace/adapt the web prototype entry point with the native application target while preserving useful UI assets.
- [ ] Map CloudStream catalog/provider concepts to native models.
- [ ] Implement native provider adapters and legal source configuration.
- [ ] Integrate search, catalog, details, favorites, history and settings.
- [ ] Add CI build and PKG validation.
- [ ] Test installation and playback on PS4 Pro / GoldHEN 13.02.

## Build status

The V7 source is now pinned as a Git submodule and a CI source-audit workflow verifies the exact upstream revision, GPL notices, native player files and Stremio provider boundary. This is source integration, not yet a compiled Tim PKG. The upstream V7 CMake build still requires its pPlay reference tree, FFmpeg-with-TLS build, OpenOrbis toolchain and packaging dependencies. No CloudStream/V7-derived PKG has been produced or tested. Hardware validation remains a separate step.

## Reproducible PKG build pipeline

A dedicated GitHub Actions workflow now builds the pinned native V7 project rather than the older web prototype:
`.github/workflows/cloudstream-v7-ps4-pkg.yml`. It provisions the Linux OpenOrbis/PacBrew toolchain, LLVM 12, the pPlay reference target and FFmpeg TLS; then it runs the upstream Release verification, validates the generated PKG and uploads the installable `.pkg` with SHA-256 and build metadata.

The first runner attempt stopped during Ubuntu dependency installation because `pkg-config` and `pkgconf` conflict on that image. The redundant `pkg-config` package was removed; the next workflow run must confirm the corrected environment and then expose any real toolchain or compile errors. **No project PKG has been produced yet.** The upstream V7 v0.5.0 release package is a separate baseline and is not being represented as a custom CloudStream build.

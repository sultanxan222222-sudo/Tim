# CloudStream × V7 Player integration — TIM repository

This branch is the dedicated working line for the PS4 media-player project in this repository.

- Repository: https://github.com/sultanxan222222-sudo/Tim
- Branch: `cloudstream-v7-ps4`
- Target: PS4 Pro, GoldHEN, system software 13.02
- Goal: preserve CloudStream's catalog/provider experience while using the existing native PS4 V7 Player playback engine.

## Current repository baseline

The current `main` branch is a browser-based PS4 game catalog prototype. Its root `index.html` contains the UI and styling; the README explicitly says it is not a native PS4 PKG. It does not currently contain the V7 native player source tree, CloudStream source tree, or a confirmed native PS4 build system.

The web prototype remains untouched on `main`. This isolated branch now contains the pinned native V7 source as a submodule, the CloudStream-inspired presentation model and its host tests, plus a native browsing overlay that is applied only during the reproducible PS4 build.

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
- [x] Pin the V7 native source and preserve its required licenses in the isolated branch.
- [x] Audit the upstream source boundary, native build scripts and dependencies.
- [ ] Complete the reproducible Release build and validate the generated PS4 PKG.
- [x] Keep the old web prototype and `main` branch untouched.
- [x] Map V7 movie, series and episode data into source-scoped CloudStream presentation cards.
- [ ] Expand native provider adapters beyond the existing V7/Stremio protocol subset.
- [ ] Integrate further CloudStream presentation details, search, favorites and history without breaking V7 playback.
- [x] Add CI build, source audit and host-test workflows; the PS4 PKG workflow is being hardened.
- [ ] Install and test the resulting package on PS4 Pro / GoldHEN 13.02.

## Build status

The following work is verified:
- The V7 native PS4 player is pinned as a submodule at `a13ec48cd4a51e7569ea38d2ea9e4e36eb50e575`; GPL-3.0 and NOTICE are retained.
- Source-integration audit passes.
- V7 host test suites and the CloudStream presentation mapping tests pass on clean Linux runners (344,103 V7 checks plus the mapping tests).
- A deterministic overlay now maps V7 Movies and Series browsing titles, posters and metadata through the CloudStream presentation model while preserving the original provider IDs and playback flow.

A native PS4 PKG workflow provisions LLVM 12, the hash-pinned PacBrew sysroot, OpenOrbis packaging tools, pPlay, and the FFmpeg HTTPS/TLS build. Its current attempts have reached toolchain setup, with failures being corrected at the exact failing step. **No custom Tim PKG has been produced yet.** The upstream V7 v0.5.0 release package is a separate baseline and is not being passed off as this project’s build. CI cannot perform the final hardware installation test; that remains for the PS4 Pro / GoldHEN 13.02 console.

## Reproducible PKG build pipeline

A dedicated GitHub Actions workflow now builds the pinned native V7 project rather than the older web prototype:
`.github/workflows/cloudstream-v7-ps4-pkg.yml`. It provisions the Linux OpenOrbis/PacBrew toolchain, LLVM 12, the pPlay reference target and FFmpeg TLS; then it runs the upstream Release verification, validates the generated PKG and uploads the installable `.pkg` with SHA-256 and build metadata.

The workflow now gets through Ubuntu prerequisites, signed LLVM setup and hash-verified PacBrew sysroot installation. The remaining pipeline currently builds the OpenOrbis package tools, pPlay reference, TLS-enabled FFmpeg and the V7 Release PKG; each failing step is being corrected and re-run. **No project PKG has been produced yet.** The upstream V7 v0.5.0 release package is a separate baseline and is not being represented as a custom CloudStream build.

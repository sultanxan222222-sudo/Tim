# V7 Player source integration

The native PS4 implementation is now attached as a Git submodule:

- Path: `vendor/V7Player`
- Upstream: https://github.com/realityofai32-stack/PS4-IPTV
- Pinned upstream commit: `a13ec48cd4a51e7569ea38d2ea9e4e36eb50e575`
- License: GPL-3.0 (upstream `LICENSE` and `NOTICE` remain authoritative)

## What is actually reused

The upstream tree already contains the native PS4 application, mpv/pPlay playback wrapper, FFmpeg integration, controller/input layer, persistent profiles and media-source services. Its Stremio implementation is especially relevant: `src/iptv/stremio.*` parses manifests, catalogs, metadata, episodes and stream responses; `src/app/stremio_service.*` performs requests and resolves playable direct HTTP(S) links.

This means the first compatible provider path is not a new Android runtime. It is the existing native Stremio add-on protocol implementation. CloudStream Android `.cs3` DEX extensions and Android Media3 remain incompatible with PS4 and are not copied or claimed to work.

## Current integration boundary

This repository currently pins V7 as a submodule; the upstream source is fetched by Git with:

```sh
git submodule update --init --recursive
```

The V7 application is a complete upstream native project, but it has not yet been merged into Tim's older `native/ps4` download-manager prototype. Do not build that old prototype and label it V7. The correct baseline is the V7 CMake project at `vendor/V7Player/CMakeLists.txt`, with its pPlay reference checkout and PS4 toolchain/dependencies provisioned according to upstream build documentation.

## Next implementation stages

1. Reproduce the upstream V7 PS4 baseline build from the pinned submodule.
2. Keep the upstream playback, input and rendering stack intact.
3. Add a CloudStream-inspired home/catalog experience by adapting native screens and models, not by embedding a browser or Android code.
4. Extend the existing provider interface only where required; preserve Stremio direct-stream limitations and add native providers as separate adapters.
5. Produce a PKG, validate metadata and artifact integrity, then request a real PS4 Pro / GoldHEN 13.02 installation and playback test.

A submodule pin and source audit are not a compiled PKG. Hardware validation remains outstanding.

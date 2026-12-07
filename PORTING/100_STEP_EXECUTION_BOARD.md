# 100-step execution board — CloudStream × V7 Player × PS4

This is a sequenced work board, not a claim that all 100 tasks are already complete. Work is split into independent lanes and merged only after tests pass. V7 remains the playback foundation; Android CloudStream APK code and .cs3 DEX extensions are not PS4-compatible.

## Lane A — Source, legal and reproducible baseline
- [x] 01 Pin V7 upstream commit as a submodule.
- [x] 02 Preserve upstream GPL-3.0 license.
- [x] 03 Preserve upstream NOTICE and third-party attribution.
- [x] 04 Record Android/PS4 compatibility boundary.
- [x] 05 Audit native player and Stremio parser entry points.
- [x] 06 Add source-pin CI validation.
- [x] 07 Add host-test CI workflow.
- [ ] 08 Make host tests pass on a clean runner.
- [ ] 09 Provision Linux OpenOrbis toolchain in CI.
- [ ] 10 Reproduce upstream PS4 PKG build.
- [ ] 11 Validate PKG metadata and content ID.
- [ ] 12 Archive build logs and checksums.
- [ ] 13 Verify license/source-distribution obligations.
- [ ] 14 Establish firmware 13.02 test checklist.
- [ ] 15 Capture startup, memory and playback baseline metrics.

## Lane B — CloudStream-style content model and UI
- [x] 16 Define a source-scoped unified presentation card.
- [x] 17 Map V7 movie metadata into cards.
- [x] 18 Map V7 series metadata into cards.
- [x] 19 Map season episodes into cards.
- [ ] 20 Add stable source + media identity keys.
- [ ] 21 Add poster/backdrop fallback policy.
- [ ] 22 Add title/year normalization rules.
- [ ] 23 Add metadata completeness scoring.
- [ ] 24 Add provider/category grouping model.
- [ ] 25 Add catalog pagination state.
- [ ] 26 Add search query state and debounce policy.
- [ ] 27 Add sort and filter state.
- [ ] 28 Add details-screen presentation model.
- [ ] 29 Add season/episode navigation model.
- [ ] 30 Add favorites presentation.
- [ ] 31 Add Continue Watching presentation.
- [ ] 32 Add recently watched presentation.
- [ ] 33 Add empty/loading/error states.
- [ ] 34 Add offline/cache badges.
- [ ] 35 Add readable TV focus states.

## Lane C — Provider compatibility
- [ ] 36 Define native provider adapter contract.
- [ ] 37 Keep existing Stremio manifest parser.
- [ ] 38 Keep existing Stremio catalog parser.
- [ ] 39 Keep existing Stremio metadata parser.
- [ ] 40 Keep existing direct-stream parser and restrictions.
- [ ] 41 Add provider capability discovery.
- [ ] 42 Add provider configuration validation.
- [ ] 43 Add source-specific request cancellation.
- [ ] 44 Add timeout/retry policy.
- [ ] 45 Add safe URL and TLS policy.
- [ ] 46 Add response-size limits.
- [ ] 47 Add pagination limits.
- [ ] 48 Add duplicate-ID handling tests.
- [ ] 49 Add missing-metadata fallback tests.
- [ ] 50 Add malformed-response tests.
- [ ] 51 Add provider contract fixtures.
- [ ] 52 Add mock provider integration tests.
- [ ] 53 Add provider health/status UI.
- [ ] 54 Add source isolation for credentials and caches.
- [ ] 55 Document unsupported Android extension APIs.

## Lane D — Playback and media details
- [ ] 56 Preserve native mpv/FFmpeg playback engine.
- [ ] 57 Verify direct HTTP(S) stream handoff.
- [ ] 58 Verify HLS playback and TLS behavior.
- [ ] 59 Verify supported audio tracks.
- [ ] 60 Verify subtitle selection and rendering.
- [ ] 61 Verify seeking and resume.
- [ ] 62 Verify episode next-up flow.
- [ ] 63 Verify playback error mapping.
- [ ] 64 Verify User-Agent handling.
- [ ] 65 Document unsupported Referer/custom-header streams.
- [ ] 66 Document unsupported torrent streams.
- [ ] 67 Document unsupported YouTube/external links.
- [ ] 68 Measure 720p playback stability.
- [ ] 69 Measure 1080p playback stability.
- [ ] 70 Measure high-bitrate limits.
- [ ] 71 Verify network loss/reconnect behavior.
- [ ] 72 Verify player cleanup on back navigation.
- [ ] 73 Verify long-session memory stability.
- [ ] 74 Verify local media availability.
- [ ] 75 Verify USB media behavior.

## Lane E — DualShock, performance and polish
- [ ] 76 Define focus order for every screen.
- [ ] 77 Verify D-pad navigation.
- [ ] 78 Verify Cross/Back/Options mapping.
- [ ] 79 Verify triggers and shoulder buttons.
- [ ] 80 Verify search text entry.
- [ ] 81 Add focus restoration after details/back.
- [ ] 82 Add TV-GPU-friendly loading skeletons.
- [ ] 83 Optimize poster cache budgets.
- [ ] 84 Optimize catalog indexing.
- [ ] 85 Add pagination instead of giant UI lists.
- [ ] 86 Measure startup time.
- [ ] 87 Measure peak memory.
- [ ] 88 Measure controller input latency.
- [ ] 89 Verify 1080p layout.
- [ ] 90 Verify overscan-safe margins.

## Lane F — Merge, packaging and hardware acceptance
- [ ] 91 Merge provider/model changes behind tested interfaces.
- [ ] 92 Merge presentation UI changes.
- [ ] 93 Run all host tests.
- [ ] 94 Run provider mock integration tests.
- [ ] 95 Run static/security scans.
- [ ] 96 Build Release PKG.
- [ ] 97 Validate PKG metadata and contents.
- [ ] 98 Install on PS4 Pro / GoldHEN 13.02.
- [ ] 99 Test real source, search, details and playback on console.
- [ ] 100 Publish tested PKG, source revision, checksum and limitations report.

## Current truth
The V7 source pin, source audit and initial presentation mapping layer are in place. The first Windows host-test attempt failed because the pPlay reference build was called before toolchain setup and the MSVC command line exceeded its limit. The corrected Linux workflow now uses V7's native Linux host-test script and separately compiles the new mapping tests. Its result must be checked before calling tests green. No final PS4 PKG exists yet.

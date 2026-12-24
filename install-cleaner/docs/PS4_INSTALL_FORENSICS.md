# PS4 installation forensics — verified facts and implementation boundary

Last reviewed: 2026-12-24

## Findings

1. OpenOrbis is a homebrew SDK/toolchain, not a documented interface to Sony's private package-install transaction database. Its public documentation describes building and packaging homebrew, not enumerating or cleaning interrupted retail package-install transactions.
2. The public OpenOrbis headers/toolchain documentation does not establish a supported API that returns the owner transaction for arbitrary files in PS4 temporary directories. The project must not invent one.
3. Public filesystem maps for PS4 are explicitly incomplete and may contain mistakes. A path appearing in a community filesystem map is not sufficient evidence that it is safe to delete.
4. GoldHEN/PS4 package-install workflows commonly stage PKG files under /data/pkg for Package Installer. That is a package-source/staging location, not proof of an interrupted install transaction. This project will not delete files there.
5. The console's /user/download content is treated as user-owned downloads. An identifier-shaped directory name such as CUSA... does not prove that the contents are disposable.
6. On the user's console, prior inspection found unrelated voice assistant cache directories under temp paths. Directory names and age are not reliable ownership evidence.

## Source material

- OpenOrbis SDK overview: https://consolemods.org/wiki/PS4%3AOpenOrbis_SDK
- OpenOrbis build/package documentation: https://github.com/OpenOrbis/OpenOrbis-PS4-Toolchain/blob/master/docs/MD/Building%20Homebrew.md
- PS4 filesystem map (community-maintained; explicitly incomplete): https://www.psdevwiki.com/ps4/Files_on_the_PS4
- GoldHEN/package installation overview: https://consolemods.org/wiki/PS4%3AHow_to_install_PKG_files
- OpenOrbis compatibility/toolchain example: https://github.com/orbis-ports/orbis-compat

## What is not established yet

- Exact location and format of retail package-install transaction journals on firmware 13.02.
- Whether GoldHEN exposes a stable supported API for querying installer transaction state.
- Whether NULL_store records a transaction identifier that can be correlated with files created by the system installer.
- Whether the x30090019 error in the user's Alan Wake Remastered case indicates leftover storage, package integrity, entitlement/content metadata, or another cause.

No path, syscall, private symbol, or log format will be guessed to make the app appear more complete.

## Implementation contract

The first console build is a read-only diagnostic inventory. It will:
- enumerate only paths whose existence and access permissions are verified at runtime;
- show path, size, timestamps, file type and a plain-language explanation;
- label findings as UNVERIFIED unless transaction ownership is proven;
- never delete from /user/home, /user/app, /user/patch, /user/download, /data/pkg, system databases, or unknown roots;
- keep a machine-readable scan report and an audit log.

A future cleanup action requires all of:
- explicit failed/cancelled transaction evidence;
- a transaction identifier and a proven mapping from that transaction to the exact file/directory;
- proof the object is not registered as installed app, patch, DLC, save data or user download;
- preview with exact path and byte count;
- explicit controller confirmation.

If any evidence source is unavailable, the app reports: Нельзя подтвердить — не удалять.

## Next engineering tasks

1. Build a minimal OpenOrbis diagnostic PKG independent of the unrelated native/ps4 download-manager target.
2. Add a Russian controller-driven interface: Scan, Findings, Details, Export report, History.
3. Implement read-only path probing with per-path access/error reporting; do not assume every path exists.
4. Investigate transaction metadata on the actual 13.02 console using user-exported logs and read-only observations.
5. Only after step 4, implement a transaction-specific quarantine/cleanup adapter and add destructive tests.

## Status

The portable C scanner and fail-closed deletion policy have host-side tests. They are not yet a PS4 executable. No PKG has been built or console-tested.

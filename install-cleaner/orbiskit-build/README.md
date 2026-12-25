# PS4 Install Cleaner — OrbisKit-derived build

This branch replaces the experimental standalone scanner UI with a pinned OrbisKit application
baseline and a separate Install Cleaner overlay.

## Current branch architecture

- `vendor/OrbisKit`: upstream OrbisKit 1.04 pinned as a Git submodule.
- `orbiskit-overlay/`: Install Cleaner inventory scanner and deterministic source overlay.
- `orbiskit-build/`: Linux/OpenOrbis Makefile for the PS4 package.
- `.github/workflows/install-cleaner-orbiskit.yml`: builds and validates the derived PKG.

## Current implemented screen

Tools → **Installation inventory (read-only)** scans these targeted roots:

- `/user/temp`
- `/app_tmp`
- `/user/bgft/task`

It displays real paths, object types, exact byte sizes, human-readable sizes, modification times,
per-entry errors, root status, total object count and total file bytes. It does not follow symlinks.
The inventory is read-only. The legacy OrbisKit redundant-PKG deletion tool is disabled in this
build so PKG files remain protected.

## Not implemented yet

This is an inventory screen, not yet a complete failed-install residue detector. The next phase
must correlate BGFT task identity/progress with actual filesystem paths and installed app/patch/DLC
metadata. A directory name, Title ID, age, stable size, or absence from the installed-app list is
not sufficient proof of ownership.

CLEAN must remain locked until a candidate is positively tied to a failed transaction, is not
installed or queued, and passes a fresh pre-delete check plus explicit confirmation.

## Build

The GitHub Actions workflow checks out the pinned submodule, applies the overlay, builds the
GoldHEN SDK and creates a PKG using the OpenOrbis toolchain container. The package uses Title ID
`ICLE00002` so it can be installed beside the earlier diagnostic build. The resulting artifact is
named `PS4-Install-Cleaner-OrbisKit-base`.

The package build and CI checks do not substitute for testing on the target PS4 Pro with GoldHEN
13.02. Console startup, controller navigation, inventory results and safety behavior still need
hardware acceptance.

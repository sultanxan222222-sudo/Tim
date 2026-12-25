# Upstream-based PS4 Install Cleaner migration

Status: migration branch created; no destructive behavior enabled.

## Baseline decision

Use **OrbisKit** as the application/file-system/UI baseline, not as a ready-made failed-install cleaner.

- Upstream: https://github.com/hiya1985/OrbisKit
- Baseline reviewed: `main`, latest source tree inspected 2026-12-25.
- License: MIT (retain its copyright and license notices).
- Relevant existing components: GoldHEN root access, PS4-aware `kstat` layout, file browser, app inventory, package header/`param.sfo` parsing, storage analysis, and the existing `Find leftovers` screen.
- Important limitation: OrbisKit's current `Find leftovers` only finds `.pkg` files in `/data` and USB whose corresponding game/update/DLC is already installed at the same or newer version. It does **not** identify abandoned temporary installation directories or prove failed transaction ownership. Its deletion routine must not be reused as the cleaner's deletion policy.

## Transaction-state reference

Use **PS4-Games-Installer** as a technical reference for BGFT integration:

- Upstream: https://github.com/e1z0/PS4-Games-Installer
- License: GPL-2.0. If any of its source code is copied or adapted into the distributed program, preserve GPL-2.0 obligations and include corresponding source and notices. A clean-room implementation based only on documented/public behavior must be clearly distinguished from copied code.
- Relevant implementation reviewed: `src/install.cpp`, especially exact-content task lookup, progress/error checks, repeated identity verification before unregistering, and refusal to stop active/unknown tasks.
- Limitation: its code does not provide a universal, proven enumeration of every orphaned temporary directory. A BGFT task error is evidence about a task, not automatic proof that an arbitrary path belongs to it.

## Integration rules

1. Preserve the current working PS4 package build as a rollback point; do not replace the existing branch.
2. Create a separate OrbisKit-derived application tree in this branch before changing the current cleaner.
3. Keep SEARCH read-only.
4. Inventory real paths, object types, exact byte sizes, timestamps, and per-entry errors; never display placeholder `UNKNOWN` when the path itself is known.
5. Reconcile candidate Title IDs against installed apps, patches, DLC, app metadata, and BGFT state.
6. A candidate is deletable only when its exact path is tied to a positively identified failed transaction, is not registered/installed, is not active or queued, and passes a fresh pre-delete recheck plus explicit user confirmation.
7. PKG files, saves, installed titles, patches, DLC, active downloads, and ambiguous objects remain protected.
8. Keep an audit log of the evidence and exact paths for every proposed or completed cleanup.

## Acceptance gates

- Build and package validation in CI.
- PS4 Pro + GoldHEN 13.02 startup and DualShock navigation.
- Inventory test showing real names/paths and exact sizes.
- Read-only comparison against installed apps and BGFT tasks.
- Safety tests proving active, installed, unknown, changed, or unowned objects cannot be deleted.
- No CLEAN unlock until the ownership evidence path is implemented and tested on console.

## Next implementation steps

- Import the selected OrbisKit application source and build recipe into an isolated subtree.
- Rebrand its app identity and reduce the home screen to the cleaner workflow while retaining tested filesystem/controller support.
- Port or independently reimplement the required BGFT task-state adapter with explicit GPL provenance decisions.
- Add the transaction-to-path evidence layer; do not infer ownership from folder names, Title IDs, age, or stable file size alone.

# BGFT evidence research for PS4 Install Cleaner

Research date: 2026-12-25

## Findings

- The current OrbisKit inventory is only a read-only filesystem listing. It does not identify task ownership, task state, Title ID, or failed installation transactions.
- OpenOrbis publishes the BGFT declarations in `include/orbis/Bgft.h` and `include/orbis/_types/bgft.h`. The interface includes task progress and content-ID lookup, but header presence is not proof that every symbol is exported by every firmware.
- A separate PS4 installer project documents use of BGFT on PS4 firmware 13.02 + GoldHEN. Its implementation resolves BGFT symbols at runtime and treats the content-ID lookup as optional, so missing exports do not block ordinary operation. This is a useful compatibility pattern, not proof that the same export set exists on this console.
- Another PS4 payload reports a different BGFT export family on firmware 13.52. Do not copy its symbol names or ABI assumptions into the 13.02 build without runtime checks.
- The task directory suffix must not be treated as a Title ID or as proof of task ownership. A saved `d0.pdb` record that does not match a content ID is not grounds to unregister the task.
- A BGFT progress error or completed transfer alone is not proof that a directory is safe to delete. Task metadata, current BGFT state, installed content and transaction ownership must be correlated independently.

## Implementation plan

1. Keep the existing inventory read-only.
2. Add a diagnostics-only BGFT capability probe: load the BGFT module, resolve each candidate symbol independently, report available/missing symbols, and never start, stop, pause, resume or unregister a task.
3. If content-ID lookup and progress are available, query only tasks whose identity can be established from parsed metadata. Record raw return codes and progress fields.
4. Read installed-title evidence separately. An app database row alone is insufficient; require the corresponding installed content on disk and protect updates/DLC separately.
5. Parse task metadata only after the on-disk format is understood and tested against copied samples. Unknown or malformed records remain protected.
6. Produce a findings report with explicit evidence and a reason for every protected or candidate object.
7. Keep cleanup disabled until all three gates are independently proven: failed transaction, exact transaction ownership, and not installed/queued/active. Require user confirmation and retain an audit log.

## Compatibility and safety notes

- The console target is firmware 13.02. Runtime symbol probing is mandatory.
- Do not import code from GPL-licensed projects into the OrbisKit-derived codebase without first resolving the resulting licensing obligations. Their documented behavior and public API declarations can be used as research references.
- Do not use directory names, age, stable file size, or a progress error as standalone deletion criteria.
- Do not touch `/user/app`, `/user/patch`, `/user/download`, user saves, system databases, PKG files, or unknown BGFT records.

## Research references

- OpenOrbis BGFT API declarations: https://github.com/OpenOrbis/OpenOrbis-PS4-Toolchain/blob/0a1aaf9dd4a92695538bdeb09fb056d06dd11725/include/orbis/Bgft.h
- PS4 Games Installer (documents PS4 13.02 + GoldHEN target and runtime BGFT lookup): https://github.com/e1z0/PS4-Games-Installer/blob/ff40aab0a7a8cb88a17219a7f1a9eb44c825110f/src/install.cpp
- PKG Mutant Shop (documents a different export set on PS4 13.52; reference only): https://github.com/XavyProd-Git/pkg-mutant-shop/blob/ad4ee8b132525a21f6ca96704fc3c0fa3b0c1459/ps4-app/onconsole/bgft.h

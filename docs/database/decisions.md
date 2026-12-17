# Decision register

[Index](README.md) · [Requirements](../requirements/business-rules.md) · [Physical verification plan](physical-design.md) · [Coverage](traceability.md)

**Approval is a product decision, not a property of this document.** Only the first section records already approved choices. D01 and D05 were explicitly approved on 2026-12-15 for the ROLE/ACCOUNT implementation. Other Dxx entries remain proposals. See [setup and verification](setup.md) for the implemented subset.

## Approved product decisions

| Source | Approved behavior | Consequence for the proposed design |
|---|---|---|
| RF001; additional product decisions | Open registration; new accounts have regular access; two roles | ROLE has USER and ADMIN; registration cannot choose ADMIN. |
| RN002 | 5 GB logical quota per account | Count logical ownership independently from physical deduplication; D01 now fixes the quota at 5,000,000,000 bytes. |
| Additional product decisions | 100 MB per file in the MVP | Enforce a maximum before reservation and against streamed bytes; D01 now fixes the future file limit at 100,000,000 bytes. |
| RN007–008 | Trash retained for 30 days and still charged | Record trash entry time; release quota only on permanent deletion. Directory behavior is D06. |
| RN010 | Ask the user before resolving a filename conflict | No silent replacement or rename; cancellation must preserve the original. |
| RN004–005, RN011, RN015–018 | Mandatory ownership, acyclic folders, revision ownership, independent deduplicated access, reference-safe deletion, suspended-account denial | Explicit FKs plus transactional and authorization guards. |
| Additional product decisions | Initially local storage; UUID entity identifiers | Opaque local storage keys, UUID PKs; metadata separate from bytes. |
| Additional product decisions; UC13 | Portuguese and English; light and dark themes | Frontend acceptance work; no new database table is required solely by these decisions. |

## Additional approved decisions — 2026-12-15

| ID | Approved choice | Implementation boundary |
|---|---|---|
| D01 | Decimal GB/MB: Q0 = 5,000,000,000 bytes; L0 = 100,000,000 bytes | Q0 is the ACCOUNT default. L0 is documented for future upload work; no upload endpoint or limit enforcement exists yet. |
| D05 | ASCII email; trim outer ASCII whitespace and lowercase the whole address; preserve dots and +tags | Java canonicalizes and validates mailbox syntax. PostgreSQL requires canonical form with C collation and UNIQUE(email). International mailboxes remain outside this policy. |

## Proposals requiring validation before implementation

| ID | Proposed choice | Alternative and consequence | Verification / decision gate |
|---|---|---|---|
| D02 | NFC-normalized, case-sensitive names using C collation; reject boundary whitespace and path separators | Case-insensitive comparison needs an explicit Unicode folding policy and migration collision report. | `Report.pdf` and `report.pdf` coexist; canonically equivalent NFC names collide. T02. |
| D03 | Separate file and folder namespaces | A shared namespace requires a common item relation or cross-table serialization/guard. Avoid pretending two UNIQUE indexes enforce a shared namespace. | File `notes` and folder `notes` may coexist; two active files named `notes` in the same owner/root may not. T02. |
| D04 | Charge every retained version at its full byte length, even if physically deduplicated; include trash; restoration creates a new revision and incurs a new charge | Current-only charging hides potentially unbounded history; charging distinct physical objects violates logical-owner independence. | Two 20 MB revisions consume 40 MB logically; restoring one as a third consumes 60 MB. Reject if insufficient quota. T03/T05. |
| D06 | Trash a folder subtree atomically under the owner's lock; stamp only active descendants; preserve already trashed descendants' original deadlines | Reject nonempty folder deletion initially; simpler but less convenient. Per-descendant independent UI restoration needs additional UX rules. | Restore selected subtree rows still present, check all collisions first, never resurrect purged or previously trashed descendants. T06. |
| D07 | Additive grants. READ allows metadata and bytes; folder READ traverses descendants. EDIT adds rename of the explicitly granted target only; descendant EDIT is not inherited | Full editor permissions require recipient uploads charged to owner, conflict handling and a larger authorization matrix. Explicit-only folder permissions avoid inherited rights but make navigation awkward. | Removing one direct grant does not negate another inherited grant. Move-out removes inherited access; move-in introduces it. T08. Explain this in UI before a move. |
| D08 | Initial proposal: retain sanitized audit events for 90 days, then purge; remove account associations/details during account closure | Shorter retention reduces diagnostic history; longer retention increases data exposure and storage. Duration is not an approved retention/legal policy. | Synthetic expired event is removed; account deletion leaves no direct identity or sensitive details. T10. |
| D09 | Ship file links first; add read-only folder links only after explicit approval, with exactly one target per link | Separate link tables avoid XOR but add entities and repeated token rules. A single polymorphic ID loses declarative referential integrity. | Both/neither target rejected; folder target rejected in initial file-only release. T08. |
| D10 | 24-hour upload deadline, 5-minute finalizer lease and 7-day completion receipt; purge receipts earlier when their result is permanently deleted | Longer windows improve retry resilience but retain metadata/temp data. Size/timing must be checked against deployment limits. | Expired/reclaimed generation cannot finalize; retries within retention return the same result; removed session IDs return gone/not-found. T09. |
| D11 | Permit zero-byte files; no chunk rows are required, and server computes the empty-content digest | Rejecting empty files simplifies UX but is a new product restriction, not an existing rule. | Size 0 succeeds under the proposal; negative size always fails. T12. |
| D12 | Introduce UPLOAD_SESSION for whole uploads at 0.3.0; add UPLOAD_CHUNK at 0.8.0 | The imported conceptual draft introduces both only at 0.8.0. In-memory reservations lose recovery information on crashes. Another persistent reservation relation would exceed the selected core unnecessarily. | T03/T07 prove durable reserve/release before claiming reliable upload; update roadmap only after approval. |
| D13 | One application/storage worker process initially; per-object I/O leases plus database locks guard local cleanup; later distributed leases need a new design | Multiple writers without shared leases cannot safely reuse process-local guards. | T07 concurrency/crash scenarios must pass on the actual filesystem; distributed deployment remains out of scope. |

## Reconciliation with existing documents

- The architecture overview is explicitly a first conceptual model, so its four entities are a partial view, not a conflicting complete schema. Its proposed file byte count/digest are placed on STORAGE_OBJECT; FILE resolves them through its current version.
- The imported conceptual draft's UPLOAD_SESSION milestone differs from the durable-reservation requirement; D12 proposes a change without editing the approved roadmap.
- Roadmap 0.3.0 introduces upload/download before folders at 0.4.0. Root-only files work first; add nullable folder columns and FKs only when FOLDER exists.
- Trash/sharing are scheduled at 0.6.0. Before that release, expose no deletion action that would silently bypass RN007–008. Reserve deletion columns/indexes when needed; do not pretend trash is already implemented in the MVP.
- Version rows are needed for storage integrity at 0.3.0 even though history browsing/restoration are exposed only at 0.7.0. Start with one version per file.
- The existing `/api/health` response is static. It cannot satisfy database/disk readiness or monthly availability measurement by itself.
- The updated CI configuration includes a disposable PostgreSQL 17 service. Local tests verify the ROLE/ACCOUNT subset, not the full design. The PostgreSQL-backed feature workflow passed on GitHub for commit 2d6bd8e; see setup.md for the recorded run.

## Explicit future gaps

| Capability | Missing design | Why not force it into the 13 entities |
|---|---|---|
| RF021 favorites | Account-to-file/folder association; authorization-aware listing | A global file flag cannot represent different recipients' preferences. |
| RF007 recovery | Expiring single-use recovery challenges, digest storage, abuse limits | Reusing login sessions obscures different validity and consumption rules. |
| RF010 second factor | Credential registration, challenge replay prevention, recovery codes | A password column or audit JSON is not a second-factor credential model. |
| RF045 synchronization | Devices, change cursors/tombstones and conflict protocol | Current versions alone do not identify what each device has observed. |
| RF020 previews | Safe format allowlist, isolated rendering, optional derived-object model | An original object's content key is not a rendered preview. |
| Distributed storage | Shared leases, provider topology, replication and failure recovery | The LOCAL provider field is an extension point, not a replication implementation. |

The feature/database-setup branch implements ROLE and ACCOUNT only, with approved D01/D05 and migrations V1/V2. The full core is planned, not preauthorized for immediate implementation.

# Physical design and verification plan

[Index](README.md) · [Keys and FKs](logical-model.md) · [Column dictionary](data-dictionary.md) · [Pending decisions](decisions.md) · [Traceability](traceability.md)

**ROLE/ACCOUNT implementation added after the design stage.** V1/V2 and local PostgreSQL tests now cover canonical email uniqueness, FK/row constraints, defaults and timestamps. See [setup](setup.md). T01–T12 still describe larger future acceptance scenarios; no benchmark or complete registration/upload flow is claimed. Their examples depend on the identified Dxx decisions.

## Enforcement boundaries

| Mechanism | Responsibility | What it does not prove |
|---|---|---|
| Declarative PK, UNIQUE, FK, NOT NULL, CHECK | Identity, existence, same-owner composite references, root-aware namespace uniqueness, same-file current revision, valid row states | Authorization, recursive acyclicity, disk durability, aggregate quota equality |
| Controlled transactions | Lock ordering, quota reserve/convert/release, tree mutations, first-version publication, grant changes and receipt finalization | A filesystem write does not become transactional with PostgreSQL |
| Proposed triggers | BEFORE UPDATE updated_at; immutable owners/revision content; state-transition guards; READY-object check and row lock before inserting a version | Generic triggers cannot infer a product permission policy; clocks/expiry still need request checks |
| Proposed guarded write functions | reserve_upload, finalize_upload, cancel_upload, purge_file, move_folder and restore_subtree encapsulate multi-row invariants | These functions are not implemented. Their signatures and least-privilege grants must be migration-reviewed. |
| Application services | Authentication, actor/recipient checks, explicit conflict decisions, allowed names, configured size limit, password hashing, streaming and filesystem recovery | A preliminary SELECT cannot replace UNIQUE or serialize competing updates |

Proposed database role policy: the API role can use reviewed operations and read permitted metadata through the application; it cannot arbitrarily update quota counters, owner IDs, revision links or folder ancestry. Controlled database functions enforce privileged multi-row changes; avoid unrestricted table UPDATE that bypasses them. If SECURITY DEFINER is chosen later, use a fixed safe search_path, schema-qualified objects, revoked PUBLIC execution and an invoker/privilege review. No access configuration is changed here.

Use Read Committed plus explicit row locks for these protocols. Canonical lock order: affected accounts sorted by UUID, upload session if any, logical files/folders sorted by UUID, then storage objects sorted by UUID. The owner account lock serializes quota and namespace/tree mutations for that account. It trades throughput for a simple initial correctness boundary. Garbage collection takes only object/I/O locks and never subsequently acquires an account lock. Retry deadlocks/serialization failures with a bounded policy; never blindly repeat filesystem side effects.

For a folder move, obtain the owner's lock in a separate statement before the recursive validation query, so the query sees changes committed by a previous lock holder at Read Committed. All create/move/trash/restore paths must follow the same protocol; locking only the proposed parent does not prevent opposing moves.

## T01 — Concurrent email registration

Under approved D05, canonicalize both requests identically and insert with UNIQUE(accounts.email) plus canonical-form CHECK. A pre-check can improve UX but is not the guard. The unique index arbitrates simultaneous inserts: one commits; the other gets a uniqueness conflict (or an equivalent conflict result). Translate only that specific conflict into the domain duplicate-email response. Signup looks up USER server-side regardless of client role input.

Accept two different canonical addresses. Reject concurrent case variants of the same address. Reject a request to self-register as ADMIN. The repository concurrency test now verifies exactly one committed account for canonical case variants. Public signup, role assignment from HTTP input and domain error translation remain unimplemented.

## T02 — Ownership, roots, names and concurrent moves

Owner is NOT NULL and immutable. Composite parent FKs reject another owner's folder; a NULL parent skips only the containment FK, not the account FK. The self-parent CHECK rejects immediate cycles. Under the owner lock, walk the destination's ancestor chain and reject the moved folder anywhere in it. Recheck folder/ancestor trash state and authorization before updating.

Competing transactions moving A into B and B into A cannot both succeed: the first commits while holding the owner lock; the second then queries the new tree and detects the cycle. The query must occur after lock acquisition, not use an earlier cached tree.

Use N2 partial unique indexes with NULLS NOT DISTINCT so two active root files with the same owner/name conflict despite a NULL folder. For inserts/moves/restores, check conflicts before disk work, then rely on the index at commit too. If a later race creates a collision, rollback and ask again. The user can cancel, choose another name, or explicitly select a version replacement where supported; never silently overwrite. A name can be reused in different folders or by another owner. Under D03, file/folder homonyms are allowed.

Reject direct/indirect cycles, cross-owner moves and children under trashed ancestors. Accept an empty folder, a root file and identical names in different folders. Under D02 case variants are distinct; normalized equivalent names are not. None of these name decisions implies equal or different content.

## T03 — File-size boundary and atomic quota reservation

D01 was approved with decimal units. Treat all quantities as bigint bytes. The client declares size; enforce 0 <= expected_size <= L0 before writing and count actual streamed bytes with a hard stop above L0/expected_size. A false declared size cannot bypass the limit. The approved product limit is 100 MB; the approved byte number is 100,000,000; upload enforcement is still future work.

In one reservation transaction, lock the owner account, verify ACTIVE, look up an existing (owner, client_request_id) receipt, and compare its request fingerprint fields. An identical retry returns the same session; different parameters with the same key are rejected. Check available = quota - used - reserved. Increment account reserved_bytes and create an OPEN upload session carrying exactly that charge, then commit. The subtraction-based check avoids overflow in an unchecked sum. No upload stream begins before admission commits.

**Theoretical decimal example:** 50,000,000 free bytes; A and B request 40,000,000 each. A takes the lock, reserves 40,000,000 and commits; free becomes 10,000,000. B obtains the lock and fails admission. B creates no active reservation and writes no payload. If A rolls back admission, B can succeed. If A is later cancelled, one transaction moves it to a terminal state, sets its reservation to zero and decrements the account by its previous reservation; free returns to 50,000,000. Repeating cancellation changes nothing.

OPEN/FINALIZING reservations survive process restarts in PostgreSQL. Reconciliation compares accounts.reserved_bytes with the sum of those session reservations under the account lock. It also compares used_bytes with retained revision sizes. A discrepancy is investigated before repair; counters are caches of those facts, not a second billing policy.

Accept one of the two competing uploads; reject accepting both. Reject L0+1 even with abundant quota. T12 covers size zero. No database or upload execution is claimed.

## T04 — Publish exactly one current revision and finalize once

1. Claim the OPEN session under the documented lock order. Set FINALIZING, increment generation and establish a bounded lease no later than the overall expiry. Commit the claim before long I/O.
2. Assemble/write to a unique temporary key for this session/generation. Compute size and SHA-256 on the server. Record a STAGING object tied to staging_upload_session_id and staging_generation. Fsync/close bytes as appropriate to the actual filesystem; promote with an atomic rename on the same filesystem before publication.
3. In the final transaction re-lock account/session and affected logical rows. Check ACTIVE, matching generation, FINALIZING, unexpired lease/session, current permissions, same-owner destination and no trashed ancestor. A replacement must still have base_version_id as the target's current version and the recorded destination/name; otherwise release/retry through an explicit conflict flow.
4. Lock the prepared object. Verify the staged file exists and matches the computed digest/length. Change it to READY and clear staging fields in this transaction, or choose an already READY verified duplicate under T07. A file-version insert guard locks the object and rejects every non-READY state.
5. For a new file, preallocate F and V, insert FILE(F,current_version_id=V), then FILE_VERSION(V,file_id=F,number=1,object=O). F06 is deferred; commit must resolve its pair. For replacement, allocate max(version_number)+1 under the file/owner lock, insert the revision and update the current pointer. UNIQUE(file_id,version_number) is a second guard.
6. Convert reservation to logical usage atomically, set session COMPLETED with result_version_id and completed_at, zero the reservation and clear lease. With D04, charge the entire new retained version even when bytes are deduplicated. The declared size must equal verified size. All metadata/counter/result changes commit together.

If a transaction rollback occurs after disk promotion, the object remains unpublished/STAGING or an orphan file and is handled by T07. No incomplete FILE becomes externally visible. A database commit failure is never reported as successful publication just because bytes reached disk.

Concurrent finalizers serialize on the session; only the matching generation can commit. A COMPLETED retry returns its existing result and never inserts another version. An expired old worker must fail its generation/state check. The result's version must belong to the session owner and, for replacements, target_file_id; the controlled finalization operation checks this cross-row rule in addition to FKs. At purge, retained receipts may be removed; retrying that session ID must return gone/not-found, not recreate a transfer.

Reject a current_version_id belonging to another file, a committed file with no version, duplicate per-file version numbers, or a second result for one session. Accept the preallocated first-version transaction. These are planned scenarios.

## T05 — Version history, copy and logical deletion accounting

Versions are immutable. Rename/move changes FILE only. Under D04, used_bytes equals the sum of all retained version sizes owned by the account, counting identical physical objects once per logical reference and including trashed files. A logical copy creates a new FILE/version reference and charges the recipient owner, after admission; it does not gain access just by knowing the source hash. Same-owner copy requires read permission and an explicit destination conflict decision.

Restoring an old revision creates a new revision referring to its verified object and makes that new revision current. Reserve/charge its full length first; lack of quota leaves the current revision unchanged. It does not overwrite historical rows. Retention/purge of old versions must not remove the current selection or versions pinned by live upload bases/receipts without first resolving those sessions.

Permanent deletion transaction locks the owner, cancels active dependent transfers, reconciles staged objects, removes dependent base/result receipts, deletes the file (cascading its revisions, grants and links), and decreases used_bytes by the sum of removed version lengths. F06 is deferred, so the disappearing file has no dangling current pointer at commit. F11 prevents premature storage-object metadata deletion; no filesystem unlink happens inside the logical cascade. Schedule reference-aware GC separately.

Reject a quota reduction below used + reserved. Accept physically shared content while both logical charges remain. No approval of D04 or runtime accounting is implied by this proposal.

## T06 — Trash and subtree lifecycle

On file trash, set deleted_at once and leave usage unchanged. Deny normal downloads/shares for trashed targets or targets below a trashed ancestor. Proposed retention is 30 elapsed days from the recorded instant, using UTC for deterministic tests; confirm this operational interpretation when implementing cleanup. At the deadline, a retryable job permanently removes eligible content and releases charge. An object still used elsewhere survives.

Under proposed D06, trashing a folder locks its owner and stamps the active subtree with a common timestamp. Previously trashed children retain their older timestamps; no operation resets their retention by repeatedly trashing the ancestor. Block new children/moves into trashed ancestry. Restore only the selected deletion batch that still exists; preflight names and quota policies and apply the entire restore atomically. Already purged or independently trashed children remain absent/trashed. Restore to the old destination only if active; otherwise require the user to choose an active destination or root, never guess silently.

Cleanup traverses leaves first because parent FKs are RESTRICT. A parent's retention deadline may precede a descendant's if unusual earlier state exists: postpone parent purge until dependencies are eligible, do not cascade away a child prematurely. Account deletion may explicitly override the normal trash lifecycle only after a separate approved account-closure confirmation flow.

Accept trash without releasing quota and restore to an available name. Reject restore over a conflicting active name. UC10 assumes one retained 10 MB revision: charge falls only after permanent deletion. With multiple revisions D04 changes the released amount to their total; requirements must be clarified before that milestone.

## T07 — Deduplication, deletion races and disk/database failures

SHA-256 and size locate a deduplication candidate; authorization always follows FILE/ownership/grants. Clients cannot query arbitrary hashes to discover another user's content or acquire its reference. Always receive and verify the supplied content. At a matching candidate, compare verified bytes before reuse; a collision/mismatch fails safely or is quarantined, never attached to unrelated content.

At 0.8.0, after consolidating historical duplicates and repointing references safely, add a partial UNIQUE(sha256,size_bytes) WHERE state=READY. Two writers with identical content may stage separate objects. The READY uniqueness conflict chooses one canonical candidate; the losing transaction rolls back, then locks/rechecks the winner before retrying association. Its redundant physical file becomes a GC candidate. Do not catch the unique error and continue using an aborted transaction.

Attaching a revision and deleting an object must contend on the same object row lock. GC locks the object, rechecks absence of FILE_VERSION references and live staging claims, obtains the exclusive local I/O lease, and marks it DELETING before commit. New reference creation must lock/recheck state and reject DELETING even if a stale lookup saw READY. F11 alone prevents row deletion, not an unsafe disk unlink. The guarded READY check is essential.

After commit, unlink bytes with retries, then delete DELETING metadata when no references remain. If unlink fails, retain the tombstone and retry; no logical user loses a referenced object. Downloads acquire a shared local I/O lease until the byte stream is closed. The initial single-process constraint is D13; scale-out requires shared leases or an equivalent design before deployment.

| Failure point | Proposed recovery |
|---|---|
| During temporary stream | Cancel/expire the session transactionally; release reservation once; remove generation-scoped temporary files after fencing stale writers. |
| STAGING metadata exists; file missing/incomplete | Do not publish. Mark failed/expired, reconcile staging association, release quota and clean leftovers. |
| Disk promotion succeeded; metadata finalization rolled back | No public reference exists. Reconcile STAGING object/session generation; retry verified publication only if claim is still valid, otherwise mark DELETING and clean it. |
| Metadata committed; client response lost | Receipt returns the same revision on retry. No new charge or version. |
| Worker crashed while FINALIZING | After lease expiry, atomically increment generation and reclaim or expire; a late old worker cannot publish. |
| Bytes disappear after a READY commit | Fail the download; alert and recover from verified backup. Do not return successful corrupt/empty content. This is an operational failure, not solved by an FK. |
| GC crashes after unlink, before row deletion | Retry verifies the object is still DELETING/unreferenced; missing bytes make unlink idempotent, then remove metadata. |

Disk scans consider only server-controlled storage prefixes and old enough candidates, cross-check database state/session generations and acquire the same leases. They must never delete solely because a filename looks temporary. Verify keys cannot escape the storage root; MIME claims and filenames never become storage paths.

Accept deletion of one account's reference while another remains. Reject deleting the shared bytes or attaching to a DELETING object. These crash/concurrency tests are designed, not run.

## T08 — Shares, links, suspension and authorization

Authorize each request using the current target, owner status, active recipient/session and effective grants. Scope grant administration to the owner (or a separately approved administrative operation), not a caller-controlled owner field. Both accounts must be ACTIVE for authenticated sharing. Suspension of the owner blocks public links too. A token holder who is authenticated as a suspended account is denied; an anonymous link is bearer access, so it cannot identify a suspended person using a fresh unauthenticated browser. If anonymous-person restrictions are required, links must require login; that policy is not currently specified.

Under D07, direct and inherited grants are additive. READ allows metadata/download; EDIT adds rename of the explicitly granted item, not content upload, deletion, reshare or ownership transfer. Folder READ covers descendants while their ancestry remains beneath the grant. Removing a direct grant may leave inherited access. Protect the UI against claiming complete revocation when another path remains. Recheck ancestry after moves; use the owner lock for mutation and a coherent authorization snapshot before opening bytes.

Links are read-only. Enforce XOR(file_id,folder_id), and initially disallow folder targets until D09. Validate now < expires_at when set, revoked_at IS NULL, active owner, nontrashed target and any password on every request. Session/link tokens are generated with 256 bits of randomness and only their SHA-256 digests are stored; passwords use salted adaptive hashes, not SHA-256. Exclude tokens, token digests, password hashes, private content and sensitive query strings from logs/URLs reported to telemetry. Return generic not-found/denied responses without revealing private metadata; rate-limit guesses.

Revocation takes effect for newly authorized requests after commit. Bytes already delivered or a stream authorized before revocation cannot be recalled. Decide later whether to interrupt long streams explicitly; do not promise immediate erasure of downloaded copies.

Accept a valid unexpired recipient grant. Reject outsider UUID guessing, expired/revoked tokens, XOR violations, suspended owner access and suspended authenticated recipients. Revocation/expiry cases use an injected clock in future tests; nothing here is an executed security test.

## T09 — Chunk idempotency and cleanup

Every session has a fixed chunk_size_bytes and expected_size_bytes. Expected count = ceiling(size/chunk_size), zero for an approved empty file. Under the session/owner locks, accept only part numbers from zero through count-1 and the exact expected length (the last part may be smaller). Server computes each digest. Store verified part bytes under a server-generated temporary key before committing a chunk row. UNIQUE(upload_session_id,part_number) handles competing retries; a repeated identical size/digest is a no-op, different content is a conflict. It does not change the whole-file reservation.

Before finalization, require the complete contiguous set, exact total length, and rehash the assembled bytes in order. Part hashes alone do not prove the concatenated file's checksum. Claim/fence finalization through T04. Do not accept chunks for terminal sessions or for a live FINALIZING claim. Clean temporary payloads only after the session transition/lease invalidation; metadata CASCADE alone does not delete files. F24 prevents discarding a session that still owns unresolved STAGING objects.

Accept an identical retry of part 3 once. Reject different bytes under part 3, out-of-range part indices, missing part 2 at finalize, stale worker generation and repeated quota release. Return the existing completion result for an identical finalization retry within receipt retention.

## T10 — Audit, deletion and secret handling

Use allowlisted action/outcome/reason codes and synthetic request IDs. No arbitrary request-body dump. Events can have no actor for system jobs; subject_account_id supports the affected account's activity stream. Users see only authorized subject events; administrators' review rights do not imply unrestricted private file access.

Under D08, account closure removes session/grant associations, clears audit actor/subject via SET NULL and explicitly sanitizes target_id/details that could reidentify the account. A restricted retention job deletes old records. The FK action alone does not anonymize JSON or polymorphic target references. Retention, audit failure policy and operational access must be reviewed before implementation. Security-critical changes should not claim to be audited if their transactional event insert fails.

Accept a bounded reason-code event. Reject a password/token/content field in captured events or logs. These are future privacy/security checks, not completed scans of a running service.

## T11 — Queries and operational verification

Measure metadata query p95 with 50 concurrent users, documenting dataset/hardware/duration; no performance claim follows from adding indexes. Verify query plans with representative distributions. Back up PostgreSQL metadata and object bytes to a coherent recovery point; a database-only backup cannot recover content. Restore in an isolated environment and compare object hashes, revision references and quota aggregates. Availability requires scheduled probes; the static health endpoint proves response handling only.

## T12 — Boundary cases

Use the approved Q0/L0 constants once chosen. Planned accepts: exactly L0 with enough quota, one current revision, empty file if D11 approved, root folder/file, two identical contents with independent permissions. Planned rejects: negative sizes/counters, L0+1, checksum mismatch, missing required owner, both/no link targets, duplicate active root name, quota below used+reserved, cross-file current revision and incomplete chunk set. All results remain expected outcomes, not observed tests.

## Index plan by query

All indexes below are proposals. PostgreSQL PK and UNIQUE constraints already provide their unique indexes; do not create duplicates. FKs do not automatically add indexes on the referencing columns. Partial indexes apply only when query predicates imply their conditions; confirm with actual plans.

| Query / invariant | Proposed index | Existing or additional |
|---|---|---|
| Lookup by entity ID | Every table's PK(id) | Already supplied by PK |
| Login/email conflict | accounts UNIQUE(email) | Already supplied by UNIQUE |
| Role lookup / account filtering | roles UNIQUE(code); accounts(role_id) | Code already supplied; role FK index additional if admin filtering warrants it |
| Token lookup | sessions UNIQUE(token_digest); share_links UNIQUE(token_digest) | Already supplied by UNIQUE |
| Sessions for an account / expiry cleanup | sessions(account_id); sessions(expires_at) WHERE revoked_at IS NULL | Additional; account FK and expiry worker |
| Active sibling names / listing | files(owner_account_id,folder_id,name), folders(owner_account_id,parent_folder_id,name), UNIQUE NULLS NOT DISTINCT WHERE deleted_at IS NULL | Additional N2; also serves active namespace listing |
| All descendants / parent FK checks including trash | folders(owner_account_id,parent_folder_id); files(owner_account_id,folder_id) | Additional nonpartial indexes; partial active index cannot cover trashed children |
| Composite ownership FK targets | files UNIQUE(owner_account_id,id); folders UNIQUE(owner_account_id,id) | Already supplied by declared UNIQUE superkeys |
| Root and folder name search | Owner/destination/name index for exact names; substring search may later need pg_trgm GIN | No automatic wildcard-performance claim; extension/index only after measurements |
| Trash cleanup | files(deleted_at) WHERE deleted_at IS NOT NULL; folders equivalent | Additional at trash milestone; deadline calculated at query time, not a volatile index predicate |
| Version list/current membership | file_versions UNIQUE(file_id,version_number); UNIQUE(file_id,id) | Already supplied by UNIQUE; first supports per-file history ordering |
| Reference count / object purge guard | file_versions(storage_object_id) | Additional FK-side index |
| Physical key and hash lookup | storage_objects UNIQUE(provider,storage_key); (sha256,size_bytes) nonunique initially | Key already supplied; replace checksum lookup with READY-only unique index at dedup milestone after data reconciliation |
| Unfinished-object recovery | storage_objects(staging_upload_session_id) WHERE staging_upload_session_id IS NOT NULL; (state,updated_at) | Additional; staging FK and GC candidates |
| Recipient access / shares granted | target+recipient UNIQUE in both grant tables; (recipient_account_id) in each | Pair supplied by UNIQUE; recipient-only lookup additional |
| Link target purge / inspection | share_links(file_id) WHERE file_id IS NOT NULL; folder_id equivalent when enabled | Additional FK-side indexes |
| Upload retry lookup / result | upload_sessions UNIQUE(owner_account_id,client_request_id); UNIQUE(result_version_id) | Already supplied by UNIQUE, including optional receipt uniqueness |
| Upload cleanup / target pins | upload_sessions(state,expires_at), (state,lease_expires_at); (owner_account_id,destination_folder_id); (owner_account_id,target_file_id); (target_file_id,base_version_id) | Additional; workers and every composite FK's referencing path |
| Chunk sequence / cleanup | upload_chunks UNIQUE(upload_session_id,part_number); UNIQUE(storage_key) | Already supplied; no separate session-only index initially |
| Activity / audit retention | audit_logs(subject_account_id,occurred_at DESC), (actor_account_id,occurred_at DESC), (occurred_at) | Additional; consider BRIN/partitioning only after measured volume |

## Proposed Flyway order

V1 and V2 are implemented filenames. V3 and later remain planned files. Release numbers and Flyway sequence numbers serve different purposes. Introduce only the required subset of the final dictionary at each milestone. Never edit an applied migration; add a new version and verify forward migration/recovery with representative data.

| Order | Proposed migration | Scope / gate |
|---|---|---|
| V1 | V1__create_roles.sql | ROLE and two seeds; no privileged default registration. |
| V2 | V2__create_accounts.sql | ACCOUNT with approved D01/D05; UUIDs, email uniqueness, password hash, logical allowance and timestamps. First implementation release is 0.1.0 only. |
| V3 | V3__create_sessions_and_audit.sql | SESSION/AUDIT_LOG, D08 retention policy and access controls; 0.2.0. |
| V4 | V4__create_content_metadata.sql | STORAGE_OBJECT, FILE and FILE_VERSION; add deferred current-version FK after both tables exist. Root-only files, no FOLDER FK yet. This schema remains private until V5 completes the upload path. |
| V5 | V5__create_upload_reservations.sql | Whole-upload UPLOAD_SESSION and F24 staging association, guarded transitions/quota operations; D12 approval. Add FK cycles only after tables exist; no chunk API. 0.3.0. |
| V6 | V6__create_folders_and_ownership_links.sql | FOLDER, nullable folder/destination columns, composite FKs, name indexes and tree guards after D02/D03; 0.4.0. Existing root rows remain valid. |
| V7 | V7__enable_trash_lifecycle.sql | Trash timestamps/indexes, restore/purge operations after D06. Do not expose destructive delete before retention works; 0.6.0. |
| V8 | V8__create_shares_and_links.sql | FILE_SHARE, FOLDER_SHARE, SHARE_LINK after D07. File-only link constraint until D09 approval; 0.6.0. |
| V9 | V9__enable_version_history.sql | Validate/backfill version accounting and history access after D04. Existing first revisions are retained; 0.7.0. No gratuitous new table. |
| V10 | V10__create_chunks_and_enable_deduplication.sql | UPLOAD_CHUNK, chunk session fields and checksum canonicalization before READY uniqueness; 0.8.0. A safe data-consolidation plan is mandatory. |
| Later | Additional reviewed versions | Measured operational indexes, folder-link enablement or new gap entities; no pretend-complete schema for unscheduled features. |

Validate cyclic FKs against fresh PostgreSQL 17 in the implementation phase, including successful create/purge transactions and intentional commit-time failures. Migrations with large data backfills or concurrent index creation may require separate migration transactions and operational windows; decide from actual data size, not speculative DDL here.

## References

PostgreSQL distinguishes row checks from inter-row relationships and provides deferred FKs for commit-time validation. See [constraints](https://www.postgresql.org/docs/17/ddl-constraints.html). Locks and snapshot timing underpin the proposed concurrency protocols: [explicit locking](https://www.postgresql.org/docs/17/explicit-locking.html), [transaction isolation](https://www.postgresql.org/docs/17/transaction-iso.html). These references support the mechanisms, not proof that this unimplemented design passes its tests.

Partial index predicates and NULL treatment are described in [partial indexes](https://www.postgresql.org/docs/17/indexes-partial.html) and [CREATE INDEX](https://www.postgresql.org/docs/17/sql-createindex.html). Timestamp/immutability guards are proposed [triggers](https://www.postgresql.org/docs/17/sql-createtrigger.html); NFC normalization requires UTF-8 as documented in [string functions](https://www.postgresql.org/docs/17/functions-string.html).

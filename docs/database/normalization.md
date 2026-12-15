# Normalization and intentional redundancy

[Logical model](logical-model.md) · [Dictionary](data-dictionary.md) · [Transactions](physical-design.md)

**Analysis of the proposed design, not a database experiment.** A UUID identifies a row but does not eliminate repeating groups, partial dependencies or transitive dependencies. Reason about all candidate keys and domain functional dependencies (FDs), not just the chosen primary key.

## Before: a hypothetical unnormalized upload record

Imagine `upload_sheet(email, role_code, role_description, quota, filename, folder_path, versions[], recipient_emails[], part_numbers[])`. Each list hides multiple facts, folder paths duplicate ancestry and role descriptions repeat per account. Renaming a role or moving a folder requires many coordinated changes. Adding a recipient rewrites an unrelated upload record.

The following examples are theoretical and contain fictional labels only.

## First normal form (1NF)

Replace repeating versions, recipients and parts with FILE_VERSION, FILE_SHARE/FOLDER_SHARE and UPLOAD_CHUNK rows. Each row has a key and each column has one value in its domain. One grant refers to one recipient; one chunk row records one sequence number. A filename is not a comma-separated recipient list.

Before: one cell contains `parts = [0,1,2]` and another contains three digests with implicit matching positions. After: `(session_id, part_number)` identifies exactly one row containing its size and digest. Missing part 1 is queryable without parsing an array.

AUDIT_LOG.details is a bounded JSON object for optional event context, not a hidden collection of accounts, permissions or versions. Relationally queried/security-critical facts stay in typed columns. Treat JSON as an opaque domain for this model; if individual attributes become governed business facts, extract and normalize them. JSON does not automatically prove or disprove 1NF.

## Second normal form (2NF)

Every non-key fact must depend on the whole of each composite candidate key, not a proper subset. Consider a hypothetical `parts(session_id, part_number, session_expiry, part_hash)` with candidate key `(session_id, part_number)`.

- `session_id → session_expiry` is a partial dependency: expiry does not depend on the part number.
- `(session_id, part_number) → part_hash` is a whole-key dependency.

Move expiry to UPLOAD_SESSION and retain hash in UPLOAD_CHUNK. The same principle keeps file owner/name out of FILE_VERSION: `(file_id, version_number)` identifies a revision, while `file_id → owner_account_id, name` belongs to FILE. A surrogate revision UUID would not repair the duplicated dependency by itself.

## Third normal form (3NF)

For every nontrivial FD X → A, X must be a superkey or A a prime attribute for strict 3NF. Avoid describing a relation as 3NF merely because the columns look small.

Before: `revisions(id, file_id, version_number, storage_object_id, object_sha256, object_size)` duplicates `storage_object_id → object_sha256, object_size`. Since a storage object can serve many revisions, storage_object_id is not a revision superkey. The dependency is transitive from a revision candidate key through the object ID. After: keep those physical facts in STORAGE_OBJECT and reference it from FILE_VERSION.

Before: `accounts(id, email, role_id, role_code)`. `role_id → role_code` causes a repeated role fact. After: ROLE owns code and ACCOUNT contains only role_id. There is one role per account, so a many-role join table is unnecessary for the approved scope.

Folder paths are not stored: a parent reference defines ancestry. This avoids changing every stored descendant path after a move. Likewise, FILE contains one current_version_id and revisions do not duplicate an is_current flag.

## Dependency and candidate-key inventory

| Relation | Minimal candidate keys | Principal FDs and review |
|---|---|---|
| roles | id; code | Either key → role facts. USER/ADMIN meanings reside here. |
| accounts | id; canonical email | Either key → profile, role_id, quota and counters. No copied role code. Counters are intentional cross-relation redundancy. |
| sessions | id; token_digest | Either key → account, expiry/revocation and last-seen. No repeated account password/status. |
| audit_logs | id | id → immutable event snapshot. Actor labels/email are deliberately absent. Optional context is restricted. |
| folders | id | id → owner, parent, name, lifecycle. Active sibling names are a partial uniqueness rule, not a global key. owner is intentional hierarchy redundancy. |
| files | id | id → owner, destination, name, current revision and lifecycle. No copied object hash or size. owner is intentional containment redundancy. |
| file_versions | id; (file_id, version_number) | Either key → object and creation instant. (file_id,id) is a nonminimal superkey for an FK. |
| storage_objects | id; (provider, storage_key) | Either key → checksum, length and state. READY-only hash/size uniqueness is conditional. Staging owner/session association is lifecycle data. |
| file_shares | id; (file_id, recipient_account_id) | Either key → permission and grant lifecycle; one row reused on regrant. |
| folder_shares | id; (folder_id, recipient_account_id) | Same dependency shape as file_shares. Owner is derived, not copied into each grant. |
| share_links | id; token_digest | Either key → target and expiry/revocation/password requirements. Neither target ID alone is unique. |
| upload_sessions | id; (owner_account_id, client_request_id) | Either key → transfer request snapshot, state and receipt. Nullable result_version_id is only conditionally unique. |
| upload_chunks | id; (upload_session_id, part_number); storage_key | Each candidate key → digest, size, session/sequence and creation instant. Session expiry/owner are not copied. |

## Deliberate exceptions and maintenance

The whole eventual schema is not claimed to be strictly free of denormalization. Each exception has a reason and a maintenance protocol:

1. **Same-owner hierarchy.** A non-root parent determines its owner, yet child folders/files also store owner_account_id. This is intentional conditional/transitive redundancy to enforce ownership directly, identify root ownership, and partition queries/locks. Composite FKs reject divergent parent/child owners. Owner transfers are unsupported; moving only changes containment within the same owner. The nullable-root case does not erase the dependency in the non-root subset.
2. **Quota ledger.** accounts.used_bytes derives from all retained version/object lengths under D04; reserved_bytes derives from outstanding upload reservations. These cached aggregates avoid repeatedly scanning history during admission. T03/T05 adjust counters and source rows in the same transaction under the account lock. A reconciliation job compares authoritative sums before any repair and reports drift. No claim that a row CHECK proves the aggregate equality.
3. **Transfer request snapshot.** destination_folder_id/requested_name/base_version_id describe the request accepted at creation, not a permanently synchronized mirror of FILE. Finalization checks the current target and rejects stale assumptions. The owner/target pair deliberately repeats ownership for a composite FK.
4. **Historical audit facts.** Event outcome/time remain true for that event even if current account state changes. Do not update past events to mirror current state. Sanitization and retention are controlled exceptions, pending D08.
5. **Canonicalization.** Store canonical email only and canonical filenames only. There is no separate lowercase key requiring dual writes. If original-form email is later needed, document its dependency and synchronization explicitly.

## Worked review exercise

Proposed `file_versions(id, file_id, version_number, owner_email, object_size, storage_object_id)` has a UUID, yet owner_email depends on the file's account and object_size depends on the object. Remove those copies. Resolve owner through FILE → ACCOUNT and size through STORAGE_OBJECT. Preserve `(file_id, version_number)` uniqueness and keep the composite current-version FK.

This transformation avoids stale copies; it does not prove performance. Index choices and any future denormalization must follow measured query workloads. No query benchmark or migration was run in this documentation stage.

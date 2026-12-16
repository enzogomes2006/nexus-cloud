# Logical model

[Database index](README.md) · [Dictionary](data-dictionary.md) · [Physical design](physical-design.md) · [Decisions](decisions.md)

**Incremental schema: ROLE and ACCOUNT implemented; the other 11 entities remain proposed.** See [setup](setup.md) for executable migrations and verification. Singular conceptual names map to plural snake_case tables. Every table has id UUID NOT NULL PRIMARY KEY. All UUID foreign-key columns have the same type. IDs and owners are immutable; all foreign keys use ON UPDATE NO ACTION. All constraints are immediate unless F06 explicitly says deferred.

## Entity-to-table map

| Entity | Table | Planned introduction |
|---|---|---|
| ROLE | `roles` | 0.1.0 |
| ACCOUNT | `accounts` | 0.1.0; counters used from 0.3.0 |
| SESSION | `sessions` | 0.2.0 |
| AUDIT_LOG | `audit_logs` | 0.2.0 |
| FOLDER | `folders` | 0.4.0 |
| FILE | `files` | 0.3.0; folder FK added in 0.4.0 |
| FILE_VERSION | `file_versions` | 0.3.0; history exposed in 0.7.0 |
| STORAGE_OBJECT | `storage_objects` | 0.3.0; deduplication in 0.8.0 |
| FILE_SHARE | `file_shares` | 0.6.0 |
| FOLDER_SHARE | `folder_shares` | 0.6.0 |
| SHARE_LINK | `share_links` | 0.6.0; folder links gated by D09 |
| UPLOAD_SESSION | `upload_sessions` | 0.3.0 proposed early introduction D12; chunks in 0.8.0 |
| UPLOAD_CHUNK | `upload_chunks` | 0.8.0 |

## Relations and keys

The column lists below are complete; types, nullability, defaults and examples are in the dictionary. id is a candidate key everywhere. Other listed UNIQUE sets are candidate keys only when minimal and non-null for every row. The owner/id and file/id pairs are redundant superkeys needed as composite FK targets, not additional minimal candidate keys. Conditional indexes and nullable tokens/receipt IDs are not global candidate keys.

### ROLE / `roles`

`roles(id, code, created_at)`

Nullable: none. All other columns are NOT NULL.

Declared UNIQUE sets beyond the PK: (code).

- Seed exactly USER and ADMIN; signup resolves USER server-side.

### ACCOUNT / `accounts`

`accounts(id, role_id, email, password_hash, display_name, status, quota_bytes, used_bytes, reserved_bytes, created_at, updated_at)`

Nullable: none. All other columns are NOT NULL.

Declared UNIQUE sets beyond the PK: (email).

- Q1: used_bytes <= quota_bytes AND reserved_bytes <= quota_bytes - used_bytes (overflow-safe).
- E1: database CHECK requires canonical ASCII email; syntactic mailbox validation stays in the application.
- Changing a password revokes sessions atomically; quota decreases below used + reserved are rejected.

### SESSION / `sessions`

`sessions(id, account_id, token_digest, expires_at, revoked_at, last_seen_at, created_at)`

Nullable: revoked_at, last_seen_at. All other columns are NOT NULL.

Declared UNIQUE sets beyond the PK: (token_digest).

- Unique token digest; raw token returned once, never persisted.
- An unrevoked, unexpired session is insufficient if the account is not ACTIVE.

### AUDIT_LOG / `audit_logs`

`audit_logs(id, actor_account_id, subject_account_id, action, outcome, target_kind, target_id, request_id, details, occurred_at)`

Nullable: actor_account_id, subject_account_id, target_kind, target_id, request_id. All other columns are NOT NULL.

Declared UNIQUE sets beyond the PK: none.

- target_kind and target_id are either both NULL or both non-NULL.
- Append-only application role; anonymization/retention worker is an explicitly restricted exception.

### FOLDER / `folders`

`folders(id, owner_account_id, parent_folder_id, name, deleted_at, created_at, updated_at)`

Nullable: parent_folder_id, deleted_at. All other columns are NOT NULL.

Declared UNIQUE sets beyond the PK: (owner_account_id, id).

- CHECK parent_folder_id IS NULL OR parent_folder_id <> id; recursive cycles require T02.
- N1 active-name uniqueness uses owner, nullable parent and name; D02/D03/D06 are proposals.

### FILE / `files`

`files(id, owner_account_id, folder_id, name, current_version_id, deleted_at, created_at, updated_at)`

Nullable: folder_id, deleted_at. All other columns are NOT NULL.

Declared UNIQUE sets beyond the PK: (owner_account_id, id).

- N1 active-name uniqueness uses owner, nullable folder and name.
- The current-version FK is composite and deferred; see F06 and T04. There is no committed FILE without a version.

### FILE_VERSION / `file_versions`

`file_versions(id, file_id, version_number, storage_object_id, created_at)`

Nullable: none. All other columns are NOT NULL.

Declared UNIQUE sets beyond the PK: (file_id, version_number); (file_id, id).

- Version number is allocated under the file/owner lock. No mutable is_current flag.
- INSERT must lock the storage object and confirm READY; changing content pointers is disallowed.

### STORAGE_OBJECT / `storage_objects`

`storage_objects(id, staging_upload_session_id, staging_generation, provider, storage_key, sha256, size_bytes, state, created_at, updated_at)`

Nullable: staging_upload_session_id, staging_generation. All other columns are NOT NULL.

Declared UNIQUE sets beyond the PK: (provider, storage_key).

- Both staging fields are non-NULL iff state is STAGING; finalization verifies the live session generation.
- Content checksum and size become immutable when READY.
- At 0.8.0 only: partial UNIQUE(sha256, size_bytes) WHERE state = READY, after canonicalizing existing duplicates; not a global candidate key.

### FILE_SHARE / `file_shares`

`file_shares(id, file_id, recipient_account_id, permission, expires_at, revoked_at, created_at, updated_at)`

Nullable: expires_at, revoked_at. All other columns are NOT NULL.

Declared UNIQUE sets beyond the PK: (file_id, recipient_account_id).

- A regrant updates the same target/recipient row; audit events retain the history.
- Owner self-sharing and grants by non-owners are rejected in the authorization transaction.

### FOLDER_SHARE / `folder_shares`

`folder_shares(id, folder_id, recipient_account_id, permission, expires_at, revoked_at, created_at, updated_at)`

Nullable: expires_at, revoked_at. All other columns are NOT NULL.

Declared UNIQUE sets beyond the PK: (folder_id, recipient_account_id).

- A regrant updates the same target/recipient row; audit events retain the history.
- Owner self-sharing and grants by non-owners are rejected in the authorization transaction.

### SHARE_LINK / `share_links`

`share_links(id, file_id, folder_id, token_digest, password_hash, expires_at, revoked_at, created_at)`

Nullable: file_id, folder_id, password_hash, expires_at, revoked_at. All other columns are NOT NULL.

Declared UNIQUE sets beyond the PK: (token_digest).

- CHECK exactly one of file_id and folder_id is non-NULL (exclusive OR).
- Initial file-link release additionally requires folder_id IS NULL until D09 approval. Links are read-only.

### UPLOAD_SESSION / `upload_sessions`

`upload_sessions(id, owner_account_id, client_request_id, destination_folder_id, target_file_id, base_version_id, requested_name, expected_size_bytes, expected_sha256, chunk_size_bytes, reserved_bytes, state, generation, lease_expires_at, result_version_id, expires_at, completed_at, created_at, updated_at)`

Nullable: destination_folder_id, target_file_id, base_version_id, expected_sha256, lease_expires_at, result_version_id, completed_at. All other columns are NOT NULL.

Declared UNIQUE sets beyond the PK: (owner_account_id, client_request_id).

- UNIQUE(result_version_id) for non-NULL results; NULL values may repeat.
- target_file_id and base_version_id are both NULL or both non-NULL.
- State/result/time/reservation CHECKs enforce the combinations in U1; ownership/result membership needs T04.

### UPLOAD_CHUNK / `upload_chunks`

`upload_chunks(id, upload_session_id, part_number, size_bytes, sha256, storage_key, created_at)`

Nullable: none. All other columns are NOT NULL.

Declared UNIQUE sets beyond the PK: (upload_session_id, part_number); (storage_key).

- A retry with the same part number and identical size/digest is a no-op; differing content is rejected.
- Rows are inserted only after verified temporary writes. Cleanup of disk files is not a SQL cascade.

## Foreign keys and deletion actions

| ID | Child columns | Referenced unique columns | ON DELETE | Reason |
|---|---|---|---|---|
| F01 | `accounts(role_id)` | `roles(id)` | RESTRICT | Do not remove a role while accounts use it. |
| F02 | `sessions(account_id)` | `accounts(id)` | CASCADE | Account removal invalidates dependent sessions. |
| F03 | `audit_logs(actor_account_id)` | `accounts(id)` | SET NULL | Retain approved anonymized audit history; D08 pending. |
| F04 | `audit_logs(subject_account_id)` | `accounts(id)` | SET NULL | Remove the direct personal association; scrub related event details too. |
| F05 | `folders(owner_account_id)` | `accounts(id)` | RESTRICT | Account closure must explicitly dispose of owned content. |
| F06 | `files(id, current_version_id)` | `file_versions(file_id, id)` | NO ACTION, deferred | DEFERRABLE INITIALLY DEFERRED: current revision must belong to this file at commit. |
| F07 | `folders(owner_account_id, parent_folder_id)` | `folders(owner_account_id, id)` | RESTRICT | Composite ownership guard; nullable parent uses MATCH SIMPLE. Roots still have F05. |
| F08 | `files(owner_account_id)` | `accounts(id)` | RESTRICT | Content deletion and quota release require an explicit transaction. |
| F09 | `files(owner_account_id, folder_id)` | `folders(owner_account_id, id)` | RESTRICT | Same owner; nullable root skips only this composite FK, not F08. |
| F10 | `file_versions(file_id)` | `files(id)` | CASCADE | Permanent file deletion removes its revisions after dependent upload receipts are handled. |
| F11 | `file_versions(storage_object_id)` | `storage_objects(id)` | RESTRICT | Never remove content metadata while a version references it. |
| F12 | `file_shares(file_id)` | `files(id)` | CASCADE | Grant cannot outlive a permanently deleted target. |
| F13 | `file_shares(recipient_account_id)` | `accounts(id)` | CASCADE | Remove recipient grants during account closure. |
| F14 | `folder_shares(folder_id)` | `folders(id)` | CASCADE | Remove grants for a permanently deleted folder. |
| F15 | `folder_shares(recipient_account_id)` | `accounts(id)` | CASCADE | Remove recipient grants during account closure. |
| F16 | `share_links(file_id)` | `files(id)` | CASCADE | Remove link metadata when its file is purged. |
| F17 | `share_links(folder_id)` | `folders(id)` | CASCADE | Proposed folder-link lifecycle only; D09 approval required. |
| F18 | `upload_sessions(owner_account_id)` | `accounts(id)` | RESTRICT | Cancel and settle outstanding reservations before deleting the account. |
| F19 | `upload_sessions(owner_account_id, destination_folder_id)` | `folders(owner_account_id, id)` | RESTRICT | Only owner destinations; clear/delete dependent transfer rows before folder purge. |
| F20 | `upload_sessions(owner_account_id, target_file_id)` | `files(owner_account_id, id)` | RESTRICT | Replacement targets must have the same owner. |
| F21 | `upload_sessions(target_file_id, base_version_id)` | `file_versions(file_id, id)` | NO ACTION | Explicitly cancel/delete dependent sessions before removing an expected revision. |
| F22 | `upload_sessions(result_version_id)` | `file_versions(id)` | NO ACTION | Receipt remains valid while retained; delete receipt before purging its result. |
| F23 | `upload_chunks(upload_session_id)` | `upload_sessions(id)` | CASCADE | Remove part metadata; worker separately cleans temporary disk objects. |
| F24 | `storage_objects(staging_upload_session_id)` | `upload_sessions(id)` | RESTRICT | Do not discard an upload receipt until its unfinished objects have been reconciled. |

## Additional named constraints

- E1 (approved D05): store one canonical ASCII email stored after trimming boundary ASCII whitespace and lowercasing the full address; CHECK canonical form, define the email column with C collation and declare UNIQUE(email). Do not remove dots or plus tags. The application validates mailbox syntax. Non-ASCII mailboxes remain unsupported until a reviewed internationalization policy. A pre-query is only user feedback; UNIQUE decides concurrent registration. D05 was approved on 2026-12-15; V2 enforces its canonical storage rule.
- N1: propose NFC-normalized names with deterministic C collation, case-sensitive comparison, 1..255 characters, no slash, backslash or control characters, and neither dot nor dot-dot. Reject boundary whitespace instead of silently renaming. Database CHECKs enforce the canonical and allowed shape; the API validates first. Unicode NFC requires UTF-8. Files and folders have separate namespaces (D03).
- N2: one partial unique index per table, on (owner_account_id, folder_id, name) for files and (owner_account_id, parent_folder_id, name) for folders, both NULLS NOT DISTINCT WHERE deleted_at IS NULL. NULLS NOT DISTINCT makes root collisions enforceable. Trash may contain duplicate names; restoration re-enters the active index and can conflict. These indexes are scoped uniqueness rules, not whole-relation candidate keys.
- U1: OPEN/FINALIZING sessions have reserved_bytes = expected_size_bytes and no result/completed_at; all terminal states have reserved_bytes = 0. COMPLETED iff result_version_id and completed_at are non-NULL. Only FINALIZING has lease_expires_at. All sizes/counters are nonnegative; chunk_size_bytes is positive. lease_expires_at must be after created_at and no later than expires_at. The file-size ceiling is checked in the controlled reservation service against approved L0, not silently hardcoded as an approved default.
- U2: UNIQUE(result_version_id) allows many NULLs but only one receipt per non-NULL version. A completed receipt is retained for the proposed retry window; deletion of a file/version first handles dependent receipts and reservations. Reusing a purged session ID returns not-found/gone, never a new finalization.
- Timestamps: expiry/revocation/deletion values must be ordered relative to creation when present. No volatile current-time CHECK is used to model expiry; authorization evaluates the clock on each use.

## Current-version cycle and ownership

Preallocate file ID F and revision ID V. Insert files(F, current_version_id=V), then file_versions(V, file_id=F, version_number=1, storage_object_id=O), then commit. F06 is deferred, so intermediate incompleteness is allowed only inside that transaction. Its composite pair (F,V) rejects a current revision from another file. NOT NULL plus this FK proves at least one revision and exactly one selected current revision at commit. A rollback publishes neither. No is_current flag is duplicated on revisions.

NULL parent is a virtual root owned by the non-null owner_account_id; it is not a parentless owner. Composite owner-parent FKs exclude cross-owner destinations but do not exclude indirect cycles. A CHECK cannot safely inspect arbitrary other rows; recursive tree and READY-object guards are covered by transactions/triggers in the physical plan.

## Candidate-key inventory

In addition to id: roles.code; accounts.email; sessions.token_digest; storage_objects(provider, storage_key); file_versions(file_id, version_number); file_shares(file_id, recipient_account_id); folder_shares(folder_id, recipient_account_id); share_links.token_digest; upload_sessions(owner_account_id, client_request_id); upload_chunks(upload_session_id, part_number) and upload_chunks.storage_key. Folders, files and audit_logs have no proposed additional global candidate keys. Optional result IDs and READY-only hashes are conditional, not global.

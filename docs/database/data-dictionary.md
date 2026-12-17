# Data dictionary

[Database index](README.md) · [Logical model](logical-model.md) · [Decisions](decisions.md)

**Status: ROLE and ACCOUNT implemented with PostgreSQL 17; all other entities remain proposed.** See [setup and observed verification](setup.md). This is the full eventual 13-entity design, not a request to create every column in the first release. All examples are fictional; zero-byte digests are placeholders, not test evidence. Approved D01 defines Q0 = 5,000,000,000 bytes and future L0 = 100,000,000 bytes.

## Common conventions

All primary keys are application-generated UUID v4 values; no uuid extension is required. Bytes use bigint. UUID-looking examples are identifiers, not access tokens. All instants use timestamptz; store instants and format for the UI locale. created_at is immutable. updated_at starts at CURRENT_TIMESTAMP and a BEFORE UPDATE trigger (implemented for ACCOUNT, proposed for later tables) sets it with clock_timestamp() on every row mutation, including direct administrative SQL; it is not advanced automatically by the type or DEFAULT. Time predicates use the database clock and expiry is exclusive (now >= expires_at means expired).

Mandatory = SQL NOT NULL. A nullable field can still be mandatory in a particular state. NULL defaults do not waive conditional CHECKs. Foreign keys, including composite membership checks, are enumerated in logical-model.md. ROLE/ACCOUNT types are validated locally; later table types remain proposals. No production deployment is claimed.

## ROLE — `roles`

Classify accounts as regular users or administrators.

| Column | Purpose | PostgreSQL type | Size / unit | Mandatory | Default | Constraints | Reference | Fictional example |
|---|---|---|---|---|---|---|---|---|
| `id` | Stable entity identity | `uuid` | 128 bits | yes | application-generated UUID v4 | primary key | none | 00000000-0000-4000-8000-000000000001 |
| `code` | Stable authorization role code | `varchar(16)` | max 16 characters | yes | none | UNIQUE; USER or ADMIN | none | USER |
| `created_at` | Creation instant | `timestamptz` | instant; display UTC | yes | CURRENT_TIMESTAMP | immutable | none | 2030-01-15T12:00:00Z |

## ACCOUNT — `accounts`

Identity, access status and logical quota ledger.

| Column | Purpose | PostgreSQL type | Size / unit | Mandatory | Default | Constraints | Reference | Fictional example |
|---|---|---|---|---|---|---|---|---|
| `id` | Stable entity identity | `uuid` | 128 bits | yes | application-generated UUID v4 | primary key | none | 00000000-0000-4000-8000-000000000001 |
| `role_id` | Exactly one authorization role | `uuid` | 128 bits | yes | none | foreign key | roles.id | 00000000-0000-4000-8000-000000000001 |
| `email` | Canonical sign-in email | `varchar(254)` | max 254 characters | yes | none | UNIQUE; E1 approved ASCII lowercase trimmed policy; C collation | none | reader@example.invalid |
| `password_hash` | Salted adaptive password hash | `text` | variable length | yes | none | Argon2id encoded hash; never plaintext or log output | none | [synthetic encoded hash; not a credential] |
| `display_name` | Profile label | `varchar(100)` | max 100 characters | yes | none | 1..100 characters | none | Example account |
| `status` | Account access lifecycle | `varchar(16)` | max 16 characters | yes | ACTIVE | ACTIVE, SUSPENDED, DELETING | none | ACTIVE |
| `quota_bytes` | Logical capacity; does not reserve physical disk | `bigint` | bytes | yes | 5000000000 (approved D01) | >= 0; Q1 | none | 40000000 |
| `used_bytes` | Cached charge for retained versions including trash | `bigint` | bytes | yes | 0 | >= 0; Q1; D04 pending | none | 40000000 |
| `reserved_bytes` | Cached outstanding upload reservations | `bigint` | bytes | yes | 0 | >= 0; Q1 | none | 40000000 |
| `created_at` | Creation instant | `timestamptz` | instant; display UTC | yes | CURRENT_TIMESTAMP | immutable | none | 2030-01-15T12:00:00Z |
| `updated_at` | Last mutation instant | `timestamptz` | instant; display UTC | yes | CURRENT_TIMESTAMP | BEFORE UPDATE trigger implemented in V2 | none | 2030-01-15T12:00:00Z |

## SESSION — `sessions`

Revocable authenticated session.

| Column | Purpose | PostgreSQL type | Size / unit | Mandatory | Default | Constraints | Reference | Fictional example |
|---|---|---|---|---|---|---|---|---|
| `id` | Stable entity identity | `uuid` | 128 bits | yes | application-generated UUID v4 | primary key | none | 00000000-0000-4000-8000-000000000001 |
| `account_id` | Session principal | `uuid` | 128 bits | yes | none | foreign key | accounts.id | 00000000-0000-4000-8000-000000000001 |
| `token_digest` | SHA-256 of a random 256-bit session token | `bytea` | 32 bytes | yes | none | octet_length = 32; never an authorization credential | none | 32 zero bytes (synthetic) |
| `expires_at` | Absolute session expiry | `timestamptz` | instant; display UTC | yes | none | > created_at | none | 2030-01-15T12:00:00Z |
| `revoked_at` | Explicit revocation instant | `timestamptz` | instant; display UTC | no | NULL | NULL or >= created_at | none | 2030-01-15T12:00:00Z |
| `last_seen_at` | Optional last authenticated request | `timestamptz` | instant; display UTC | no | NULL | NULL or >= created_at | none | 2030-01-15T12:00:00Z |
| `created_at` | Creation instant | `timestamptz` | instant; display UTC | yes | CURRENT_TIMESTAMP | immutable | none | 2030-01-15T12:00:00Z |

## AUDIT_LOG — `audit_logs`

Allowlisted security and operational event.

| Column | Purpose | PostgreSQL type | Size / unit | Mandatory | Default | Constraints | Reference | Fictional example |
|---|---|---|---|---|---|---|---|---|
| `id` | Stable entity identity | `uuid` | 128 bits | yes | application-generated UUID v4 | primary key | none | 00000000-0000-4000-8000-000000000001 |
| `actor_account_id` | Initiating account; NULL for system/anonymized events | `uuid` | 128 bits | no | NULL | foreign key | accounts.id | 00000000-0000-4000-8000-000000000001 |
| `subject_account_id` | Account whose activity stream receives this event | `uuid` | 128 bits | no | NULL | foreign key | accounts.id | 00000000-0000-4000-8000-000000000001 |
| `action` | Stable event code | `varchar(64)` | max 64 characters | yes | none | allowlisted; nonempty | none | UPLOAD_FAILED |
| `outcome` | Event outcome | `varchar(16)` | max 16 characters | yes | none | SUCCESS, DENIED, ERROR | none | DENIED |
| `target_kind` | Optional entity category; not a polymorphic FK | `varchar(32)` | max 32 characters | no | NULL | paired with target_id | none | FILE |
| `target_id` | Optional historical target identifier | `uuid` | 128 bits | no | NULL | no FK: events may outlive targets | none | 00000000-0000-4000-8000-000000000001 |
| `request_id` | Synthetic request correlation identifier | `uuid` | 128 bits | no | NULL | none | none | 00000000-0000-4000-8000-000000000001 |
| `details` | Bounded allowlisted context | `jsonb` | JSON object; proposed 4 KiB cap | yes | {} | object only; <= 4096 serialized bytes; no secrets or file contents | none | {"reason_code":"QUOTA_EXCEEDED"} |
| `occurred_at` | Event occurrence instant | `timestamptz` | instant; display UTC | yes | CURRENT_TIMESTAMP | none | none | 2030-01-15T12:00:00Z |

## FOLDER — `folders`

Owned directory; NULL parent denotes the virtual account root.

| Column | Purpose | PostgreSQL type | Size / unit | Mandatory | Default | Constraints | Reference | Fictional example |
|---|---|---|---|---|---|---|---|---|
| `id` | Stable entity identity | `uuid` | 128 bits | yes | application-generated UUID v4 | primary key | none | 00000000-0000-4000-8000-000000000001 |
| `owner_account_id` | Mandatory immutable owner | `uuid` | 128 bits | yes | none | foreign key | accounts.id | 00000000-0000-4000-8000-000000000001 |
| `parent_folder_id` | Optional containing folder of the same owner | `uuid` | 128 bits | no | NULL | foreign key | folders.id | 00000000-0000-4000-8000-000000000001 |
| `name` | User-visible name; not a disk path | `varchar(255)` | max 255 characters | yes | none | N1: NFC, nonempty, no separators, C collation; D02 pending | none | report.pdf |
| `deleted_at` | Trash entry instant | `timestamptz` | instant; display UTC | no | NULL | NULL = active; >= created_at | none | 2030-01-15T12:00:00Z |
| `created_at` | Creation instant | `timestamptz` | instant; display UTC | yes | CURRENT_TIMESTAMP | immutable | none | 2030-01-15T12:00:00Z |
| `updated_at` | Last mutation instant | `timestamptz` | instant; display UTC | yes | CURRENT_TIMESTAMP | planned BEFORE UPDATE trigger | none | 2030-01-15T12:00:00Z |

## FILE — `files`

Published logical file with one current version; retained trash is still published data.

| Column | Purpose | PostgreSQL type | Size / unit | Mandatory | Default | Constraints | Reference | Fictional example |
|---|---|---|---|---|---|---|---|---|
| `id` | Stable entity identity | `uuid` | 128 bits | yes | application-generated UUID v4 | primary key | none | 00000000-0000-4000-8000-000000000001 |
| `owner_account_id` | Mandatory immutable owner | `uuid` | 128 bits | yes | none | foreign key | accounts.id | 00000000-0000-4000-8000-000000000001 |
| `folder_id` | Optional destination of the same owner | `uuid` | 128 bits | no | NULL | foreign key | folders.id | 00000000-0000-4000-8000-000000000001 |
| `name` | User-visible name; not a disk path | `varchar(255)` | max 255 characters | yes | none | N1: NFC, nonempty, no separators, C collation; D02 pending | none | report.pdf |
| `current_version_id` | Exactly one current revision belonging to this file | `uuid` | 128 bits | yes | none | foreign key | file_versions.id | 00000000-0000-4000-8000-000000000001 |
| `deleted_at` | Trash entry instant | `timestamptz` | instant; display UTC | no | NULL | NULL = active; >= created_at | none | 2030-01-15T12:00:00Z |
| `created_at` | Creation instant | `timestamptz` | instant; display UTC | yes | CURRENT_TIMESTAMP | immutable | none | 2030-01-15T12:00:00Z |
| `updated_at` | Last mutation instant | `timestamptz` | instant; display UTC | yes | CURRENT_TIMESTAMP | planned BEFORE UPDATE trigger | none | 2030-01-15T12:00:00Z |

## FILE_VERSION — `file_versions`

Immutable revision metadata pointing to verified physical bytes.

| Column | Purpose | PostgreSQL type | Size / unit | Mandatory | Default | Constraints | Reference | Fictional example |
|---|---|---|---|---|---|---|---|---|
| `id` | Stable entity identity | `uuid` | 128 bits | yes | application-generated UUID v4 | primary key | none | 00000000-0000-4000-8000-000000000001 |
| `file_id` | One logical parent file | `uuid` | 128 bits | yes | none | foreign key | files.id | 00000000-0000-4000-8000-000000000001 |
| `version_number` | Revision ordinal within one file | `bigint` | ordinal, not bytes | yes | none | > 0; UNIQUE(file_id, version_number) | none | 1 |
| `storage_object_id` | Verified READY content object | `uuid` | 128 bits | yes | none | foreign key | storage_objects.id | 00000000-0000-4000-8000-000000000001 |
| `created_at` | Creation instant | `timestamptz` | instant; display UTC | yes | CURRENT_TIMESTAMP | immutable | none | 2030-01-15T12:00:00Z |

## STORAGE_OBJECT — `storage_objects`

Physical bytes independent of logical ownership or access permissions.

| Column | Purpose | PostgreSQL type | Size / unit | Mandatory | Default | Constraints | Reference | Fictional example |
|---|---|---|---|---|---|---|---|---|
| `id` | Stable entity identity | `uuid` | 128 bits | yes | application-generated UUID v4 | primary key | none | 00000000-0000-4000-8000-000000000001 |
| `staging_upload_session_id` | Transfer responsible for an unfinished object; cleared on READY/DELETING | `uuid` | 128 bits | no | NULL | foreign key | upload_sessions.id | 00000000-0000-4000-8000-000000000001 |
| `staging_generation` | Finalizer generation responsible for staging | `bigint` | counter | no | NULL | >= 0; paired with staging_upload_session_id | none | 1 |
| `provider` | Storage adapter | `varchar(16)` | max 16 characters | yes | LOCAL | LOCAL initially | none | LOCAL |
| `storage_key` | Server-generated relative opaque key | `text` | variable length | yes | none | UNIQUE(provider, storage_key); <= 1024 characters; no traversal | none | objects/00000000-0000-4000-8000-000000000010 |
| `sha256` | Verified content checksum | `bytea` | 32 bytes | yes | none | octet_length = 32; never an authorization credential | none | 32 zero bytes (synthetic) |
| `size_bytes` | Exact physical content length | `bigint` | bytes | yes | none | >= 0 | none | 40000000 |
| `state` | Storage finalization/garbage-collection lifecycle | `varchar(16)` | max 16 characters | yes | STAGING | STAGING, READY, DELETING | none | READY |
| `created_at` | Creation instant | `timestamptz` | instant; display UTC | yes | CURRENT_TIMESTAMP | immutable | none | 2030-01-15T12:00:00Z |
| `updated_at` | Last mutation instant | `timestamptz` | instant; display UTC | yes | CURRENT_TIMESTAMP | planned BEFORE UPDATE trigger | none | 2030-01-15T12:00:00Z |

## FILE_SHARE — `file_shares`

One recipient grant; revocation does not transfer ownership.

| Column | Purpose | PostgreSQL type | Size / unit | Mandatory | Default | Constraints | Reference | Fictional example |
|---|---|---|---|---|---|---|---|---|
| `id` | Stable entity identity | `uuid` | 128 bits | yes | application-generated UUID v4 | primary key | none | 00000000-0000-4000-8000-000000000001 |
| `file_id` | Exactly one shared target | `uuid` | 128 bits | yes | none | foreign key | files.id | 00000000-0000-4000-8000-000000000001 |
| `recipient_account_id` | Exactly one registered recipient | `uuid` | 128 bits | yes | none | foreign key | accounts.id | 00000000-0000-4000-8000-000000000001 |
| `permission` | Proposed permission tier | `varchar(8)` | max 8 characters | yes | READ | READ or EDIT; D07 defines limited semantics | none | READ |
| `expires_at` | Optional grant deadline | `timestamptz` | instant; display UTC | no | NULL | NULL or > created_at | none | 2030-01-15T12:00:00Z |
| `revoked_at` | Revocation instant | `timestamptz` | instant; display UTC | no | NULL | NULL or >= created_at | none | 2030-01-15T12:00:00Z |
| `created_at` | Creation instant | `timestamptz` | instant; display UTC | yes | CURRENT_TIMESTAMP | immutable | none | 2030-01-15T12:00:00Z |
| `updated_at` | Last mutation instant | `timestamptz` | instant; display UTC | yes | CURRENT_TIMESTAMP | planned BEFORE UPDATE trigger | none | 2030-01-15T12:00:00Z |

## FOLDER_SHARE — `folder_shares`

One recipient grant; revocation does not transfer ownership.

| Column | Purpose | PostgreSQL type | Size / unit | Mandatory | Default | Constraints | Reference | Fictional example |
|---|---|---|---|---|---|---|---|---|
| `id` | Stable entity identity | `uuid` | 128 bits | yes | application-generated UUID v4 | primary key | none | 00000000-0000-4000-8000-000000000001 |
| `folder_id` | Exactly one shared target | `uuid` | 128 bits | yes | none | foreign key | folders.id | 00000000-0000-4000-8000-000000000001 |
| `recipient_account_id` | Exactly one registered recipient | `uuid` | 128 bits | yes | none | foreign key | accounts.id | 00000000-0000-4000-8000-000000000001 |
| `permission` | Proposed permission tier | `varchar(8)` | max 8 characters | yes | READ | READ or EDIT; D07 defines limited semantics | none | READ |
| `expires_at` | Optional grant deadline | `timestamptz` | instant; display UTC | no | NULL | NULL or > created_at | none | 2030-01-15T12:00:00Z |
| `revoked_at` | Revocation instant | `timestamptz` | instant; display UTC | no | NULL | NULL or >= created_at | none | 2030-01-15T12:00:00Z |
| `created_at` | Creation instant | `timestamptz` | instant; display UTC | yes | CURRENT_TIMESTAMP | immutable | none | 2030-01-15T12:00:00Z |
| `updated_at` | Last mutation instant | `timestamptz` | instant; display UTC | yes | CURRENT_TIMESTAMP | planned BEFORE UPDATE trigger | none | 2030-01-15T12:00:00Z |

## SHARE_LINK — `share_links`

Revocable bearer access; folder targets remain an unapproved extension.

| Column | Purpose | PostgreSQL type | Size / unit | Mandatory | Default | Constraints | Reference | Fictional example |
|---|---|---|---|---|---|---|---|---|
| `id` | Stable entity identity | `uuid` | 128 bits | yes | application-generated UUID v4 | primary key | none | 00000000-0000-4000-8000-000000000001 |
| `file_id` | File target, exclusive with folder_id | `uuid` | 128 bits | no | NULL | foreign key | files.id | 00000000-0000-4000-8000-000000000001 |
| `folder_id` | Proposed folder target, exclusive with file_id | `uuid` | 128 bits | no | NULL | foreign key | folders.id | 00000000-0000-4000-8000-000000000001 |
| `token_digest` | SHA-256 of a random 256-bit public-link token | `bytea` | 32 bytes | yes | none | octet_length = 32; never an authorization credential | none | 32 zero bytes (synthetic) |
| `password_hash` | Optional adaptive password hash | `text` | variable length | no | NULL | never store plaintext; rate-limit verification | none | NULL |
| `expires_at` | Optional absolute expiry | `timestamptz` | instant; display UTC | no | NULL | NULL or > created_at | none | 2030-01-15T12:00:00Z |
| `revoked_at` | Explicit link revocation | `timestamptz` | instant; display UTC | no | NULL | NULL or >= created_at | none | 2030-01-15T12:00:00Z |
| `created_at` | Creation instant | `timestamptz` | instant; display UTC | yes | CURRENT_TIMESTAMP | immutable | none | 2030-01-15T12:00:00Z |

## UPLOAD_SESSION — `upload_sessions`

Durable reservation and idempotency receipt; full uploads first, chunks later.

| Column | Purpose | PostgreSQL type | Size / unit | Mandatory | Default | Constraints | Reference | Fictional example |
|---|---|---|---|---|---|---|---|---|
| `id` | Stable entity identity | `uuid` | 128 bits | yes | application-generated UUID v4 | primary key | none | 00000000-0000-4000-8000-000000000001 |
| `owner_account_id` | Authenticated uploader and charged owner | `uuid` | 128 bits | yes | none | foreign key | accounts.id | 00000000-0000-4000-8000-000000000001 |
| `client_request_id` | Client retry key for creating a transfer | `uuid` | 128 bits | yes | none | UNIQUE(owner_account_id, client_request_id) | none | 00000000-0000-4000-8000-000000000001 |
| `destination_folder_id` | Destination in the same owner namespace | `uuid` | 128 bits | no | NULL | foreign key | folders.id | 00000000-0000-4000-8000-000000000001 |
| `target_file_id` | Existing file for explicit version replacement | `uuid` | 128 bits | no | NULL | foreign key | files.id | 00000000-0000-4000-8000-000000000001 |
| `base_version_id` | Expected current version for replacement conflict detection | `uuid` | 128 bits | no | NULL | foreign key | file_versions.id | 00000000-0000-4000-8000-000000000001 |
| `requested_name` | User-visible name; not a disk path | `varchar(255)` | max 255 characters | yes | none | N1: NFC, nonempty, no separators, C collation; D02 pending | none | report.pdf |
| `expected_size_bytes` | Declared full-file length | `bigint` | bytes | yes | none | >= 0 and <= L0 in upload service; D01 approved; upload implementation pending | none | 40000000 |
| `expected_sha256` | Optional client hint; always recompute on the server | `bytea` | 32 bytes | no | NULL | octet_length = 32; never an authorization credential | none | 32 zero bytes (synthetic) |
| `chunk_size_bytes` | Fixed chunk payload size for this session | `bigint` | bytes | yes | none | > 0; full upload uses one part, except empty content | none | 40000000 |
| `reserved_bytes` | Outstanding logical charge for this attempt | `bigint` | bytes | yes | none; reservation operation supplies expected_size_bytes | open/finalizing = expected_size_bytes; terminal = 0 | none | 40000000 |
| `state` | Transfer state machine | `varchar(16)` | max 16 characters | yes | OPEN | OPEN, FINALIZING, COMPLETED, CANCELLED, FAILED, EXPIRED | none | OPEN |
| `generation` | Fencing counter for finalizer claims and cancellation | `bigint` | counter | yes | 0 | >= 0; increment on claim/reclaim/terminal cancellation | none | 1 |
| `lease_expires_at` | Finalizer lease deadline | `timestamptz` | instant; display UTC | no | NULL | present iff FINALIZING | none | 2030-01-15T12:00:00Z |
| `result_version_id` | Completion receipt; exactly one when COMPLETED | `uuid` | 128 bits | no | NULL | foreign key | file_versions.id | 00000000-0000-4000-8000-000000000001 |
| `expires_at` | Transfer deadline | `timestamptz` | instant; display UTC | yes | none | > created_at | none | 2030-01-15T12:00:00Z |
| `completed_at` | Successful commit instant | `timestamptz` | instant; display UTC | no | NULL | present iff COMPLETED; >= created_at | none | 2030-01-15T12:00:00Z |
| `created_at` | Creation instant | `timestamptz` | instant; display UTC | yes | CURRENT_TIMESTAMP | immutable | none | 2030-01-15T12:00:00Z |
| `updated_at` | Last mutation instant | `timestamptz` | instant; display UTC | yes | CURRENT_TIMESTAMP | planned BEFORE UPDATE trigger | none | 2030-01-15T12:00:00Z |

## UPLOAD_CHUNK — `upload_chunks`

Verified temporary part of a resumable upload.

| Column | Purpose | PostgreSQL type | Size / unit | Mandatory | Default | Constraints | Reference | Fictional example |
|---|---|---|---|---|---|---|---|---|
| `id` | Stable entity identity | `uuid` | 128 bits | yes | application-generated UUID v4 | primary key | none | 00000000-0000-4000-8000-000000000001 |
| `upload_session_id` | Owning transfer | `uuid` | 128 bits | yes | none | foreign key | upload_sessions.id | 00000000-0000-4000-8000-000000000001 |
| `part_number` | Zero-based chunk sequence number | `integer` | ordinal | yes | none | >= 0; UNIQUE(upload_session_id, part_number) | none | 0 |
| `size_bytes` | Verified part payload length | `bigint` | bytes | yes | none | > 0; bounds and last-part size checked under session lock | none | 40000000 |
| `sha256` | Verified checksum of this chunk | `bytea` | 32 bytes | yes | none | octet_length = 32; never an authorization credential | none | 32 zero bytes (synthetic) |
| `storage_key` | Server-generated local temporary key | `text` | variable length | yes | none | UNIQUE; <= 1024 characters; no user path input | none | temporary/00000000-0000-4000-8000-000000000011/part-0 |
| `created_at` | Creation instant | `timestamptz` | instant; display UTC | yes | CURRENT_TIMESTAMP | immutable | none | 2030-01-15T12:00:00Z |

## Using the examples

Examples are independent per-column illustrations, not complete rows or insertion fixtures. Repeated UUID/time placeholders must not be combined into a dataset: a fixture must assign distinct parent/child IDs, order expiry after creation, and select state-dependent NULLs consistently. No secret material or real user data is included.

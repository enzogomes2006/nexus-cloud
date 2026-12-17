# Conceptual data model

[Database index](README.md) · [Logical model](logical-model.md) · [Business rules](../requirements/business-rules.md) · [Roadmap](../roadmap.md)

**13-entity core: ROLE/ACCOUNT persistence, health API and backend CI configuration are implemented; 11 entities remain future work.** See [setup](setup.md) for the verification boundary. This revision expands the supplied conceptual draft with bidirectional cardinalities, current-version selection, audit subject and replacement-base relationships. Examples use anonymous accounts. Approved product rules and unresolved policies are distinguished in [decisions](decisions.md).

## Entity purposes

| Entity | Purpose | Planned milestone |
|---|---|---|
| ROLE | Classify accounts as regular users or administrators | 0.1.0 |
| ACCOUNT | Identity, access status and logical quota ledger | 0.1.0; counters used from 0.3.0 |
| SESSION | Revocable authenticated session | 0.2.0 |
| AUDIT_LOG | Allowlisted security and operational event | 0.2.0 |
| FOLDER | Owned directory; NULL parent denotes the virtual account root | 0.4.0 |
| FILE | Published logical file with one current version; retained trash is still published data | 0.3.0; folder FK added in 0.4.0 |
| FILE_VERSION | Immutable revision metadata pointing to verified physical bytes | 0.3.0; history exposed in 0.7.0 |
| STORAGE_OBJECT | Physical bytes independent of logical ownership or access permissions | 0.3.0; deduplication in 0.8.0 |
| FILE_SHARE | One recipient grant; revocation does not transfer ownership | 0.6.0 |
| FOLDER_SHARE | One recipient grant; revocation does not transfer ownership | 0.6.0 |
| SHARE_LINK | Revocable bearer access; folder targets remain an unapproved extension | 0.6.0; folder links gated by D09 |
| UPLOAD_SESSION | Durable reservation and idempotency receipt; full uploads first, chunks later | 0.3.0 proposed early introduction D12; chunks in 0.8.0 |
| UPLOAD_CHUNK | Verified temporary part of a resumable upload | 0.8.0 |

## Identity and activity

[Mermaid source](diagrams/identity.mmd)

```mermaid
erDiagram
    ROLE ||--o{ ACCOUNT : classifies
    ACCOUNT ||--o{ SESSION : opens
    ACCOUNT o|--o{ AUDIT_LOG : initiates
    ACCOUNT o|--o{ AUDIT_LOG : is_subject_of
```

| Relationship | From the left entity to the right | From the right entity to the left |
|---|---|---|
| ROLE → ACCOUNT (classifies) | 0..N accounts per role | 1 role per account |
| ACCOUNT → SESSION (opens) | 0..N sessions per account | 1 account per session |
| ACCOUNT → AUDIT_LOG (initiates) | 0..N events per actor | 0..1 actor per event |
| ACCOUNT → AUDIT_LOG (is_subject_of) | 0..N events per subject | 0..1 subject per event |

ROLE has the two approved meanings USER and ADMIN. ACCOUNT owns its quota ledger and cannot be reassigned by an upload. SESSION is revoked on logout; account suspension is checked even for an otherwise valid session. AUDIT_LOG actor and subject are optional for system events and approved anonymization. Account closure first disables access and cancels outstanding transfers; owned content requires an explicit disposal flow, not an uncontrolled account cascade. Audit retention remains D08. Administration does not imply access to private bytes.

## Ownership and navigation

[Mermaid source](diagrams/organization.mmd)

```mermaid
erDiagram
    ACCOUNT ||--o{ FOLDER : owns
    ACCOUNT ||--o{ FILE : owns
    FOLDER o|--o{ FOLDER : parents
    FOLDER o|--o{ FILE : contains
```

| Relationship | From the left entity to the right | From the right entity to the left |
|---|---|---|
| ACCOUNT → FOLDER (owns) | 0..N folders per account | 1 owner per folder |
| ACCOUNT → FILE (owns) | 0..N files per account | 1 owner per file |
| FOLDER → FOLDER (parents) | 0..N children per parent | 0..1 parent per child |
| FOLDER → FILE (contains) | 0..N files per folder | 0..1 containing folder per file |

Every file and folder has a non-optional, immutable owner. A NULL parent/folder means the virtual root of that owner; there is no root row. Empty folders and accounts without content are valid. Composite FKs enforce same-owner containment. Direct self-parenting is checked; indirect cycles and competing moves require the serialized protocol T02. Proposed N1/N2 cover root names too. Name collision is a namespace problem; equal SHA-256 is a content problem. They are independent. Proposed folder trash is an atomic subtree operation (D06); a trashed ancestor cannot accept new active descendants. Hard deletion proceeds leaves first after dependent transfers are settled.

## Versions and physical bytes

[Mermaid source](diagrams/content.mmd)

```mermaid
erDiagram
    FILE ||--|{ FILE_VERSION : has
    FILE o|--|| FILE_VERSION : selects_current
    STORAGE_OBJECT ||--o{ FILE_VERSION : supplies
```

| Relationship | From the left entity to the right | From the right entity to the left |
|---|---|---|
| FILE → FILE_VERSION (has) | 1..N revisions per published file | 1 file per revision |
| FILE → FILE_VERSION (selects_current) | 1 current revision per file | 0..1 current selection per revision |
| STORAGE_OBJECT → FILE_VERSION (supplies) | 0..N references per object | 1 object per revision |

FILE is the logical identity and retains its owner/name across revisions. FILE_VERSION is an immutable revision. STORAGE_OBJECT is the physical byte sequence, with no owner-derived authorization. A published file must have at least one revision and exactly one current member. Preallocated UUIDs and deferred F06 allow creating the first file/version in one transaction without a committed incomplete file. Zero-reference objects are legitimate staging or garbage-collection candidates, not public files. Proposed historical-version charging counts every retained revision (D04). Permanent deletion releases logical charge transactionally; physical deletion happens later only with no references or active I/O.

## Recipient grants and links

[Mermaid source](diagrams/sharing.mmd)

```mermaid
erDiagram
    ACCOUNT ||--o{ FILE_SHARE : receives
    FILE ||--o{ FILE_SHARE : grants
    ACCOUNT ||--o{ FOLDER_SHARE : receives
    FOLDER ||--o{ FOLDER_SHARE : grants
    FILE o|--o{ SHARE_LINK : link_file_target
    FOLDER o|--o{ SHARE_LINK : link_folder_target
```

| Relationship | From the left entity to the right | From the right entity to the left |
|---|---|---|
| ACCOUNT → FILE_SHARE (receives) | 0..N file grants per recipient | 1 recipient per grant |
| FILE → FILE_SHARE (grants) | 0..N grants per file | 1 file per grant |
| ACCOUNT → FOLDER_SHARE (receives) | 0..N folder grants per recipient | 1 recipient per grant |
| FOLDER → FOLDER_SHARE (grants) | 0..N grants per folder | 1 folder per grant |
| FILE → SHARE_LINK (link_file_target) | 0..N links per file | 0..1 file per link; XOR |
| FOLDER → SHARE_LINK (link_folder_target) | 0..N links per folder | 0..1 folder per link; XOR, proposed |

A grant always has one recipient and one target. A unique target/recipient pair is reused on regrant; revocation history belongs in audit events. Permission tiers and subtree inheritance are proposals D07. Revocation never changes ownership. SHARE_LINK has no recipient: possession of an unguessable token only starts authorization. Its two optional targets are collectively mandatory and mutually exclusive. Folder links remain disabled until D09 approval. Check revocation, expiry, password, owner suspension, target trash and current ancestry before every request. Reject a suspended authenticated recipient as well. Already delivered bytes cannot be revoked.

## Durable and resumable transfers

[Mermaid source](diagrams/transfers.mmd)

```mermaid
erDiagram
    ACCOUNT ||--o{ UPLOAD_SESSION : starts
    FOLDER o|--o{ UPLOAD_SESSION : destination
    FILE o|--o{ UPLOAD_SESSION : replacement_target
    FILE_VERSION o|--o{ UPLOAD_SESSION : expected_base
    UPLOAD_SESSION o|--o| FILE_VERSION : produces
    UPLOAD_SESSION o|--o{ STORAGE_OBJECT : stages
    UPLOAD_SESSION ||--o{ UPLOAD_CHUNK : receives
```

| Relationship | From the left entity to the right | From the right entity to the left |
|---|---|---|
| ACCOUNT → UPLOAD_SESSION (starts) | 0..N attempts per account | 1 authenticated owner per attempt |
| FOLDER → UPLOAD_SESSION (destination) | 0..N attempts per destination | 0..1 folder per attempt |
| FILE → UPLOAD_SESSION (replacement_target) | 0..N attempts per file | 0..1 existing file per attempt |
| FILE_VERSION → UPLOAD_SESSION (expected_base) | 0..N replacement attempts per revision | 0..1 base revision per attempt |
| UPLOAD_SESSION → FILE_VERSION (produces) | 0..1 result per attempt; 1 when completed | 0..1 producing receipt per revision |
| UPLOAD_SESSION → STORAGE_OBJECT (stages) | 0..N unfinished objects per attempt | 0..1 attempt per object; 1 while STAGING |
| UPLOAD_SESSION → UPLOAD_CHUNK (receives) | 0..N verified chunks per attempt | 1 attempt per chunk |

UPLOAD_SESSION belongs to the authenticated owner whose quota is charged. This core does not support content uploads by share recipients; proposed EDIT only allows target metadata rename. New uploads have neither target_file_id nor base_version_id; replacements have both and must match the current version at finalization. A destination may be the virtual root. Completion has exactly one result revision; retained failures have none. An existing version may have no retained producer receipt. UPLOAD_CHUNK contains one verified part, never all bytes in a database cell. Full uploads use durable sessions earlier under D12; chunk support remains 0.8.0. Expired/cancelled attempts release reservations exactly once and schedule temporary-byte cleanup. Receipt retention and empty-file behavior remain D10/D11.

## Lifecycle example (theoretical)

Account A and account B each own a logical 20 MB file. After deduplication, their independent versions can refer to one storage object. Each account is charged 20 MB. Trashing A's file keeps A's charge. After the retention deadline and a successful purge, A's logical charge is released. B retains both authorization and bytes. Object cleanup must fail while B's version references it. No scenario here has been executed against PostgreSQL.

## Scope beyond the core

Per-recipient favorites need a future account-to-item relation; an is_favorite flag on FILE cannot express different users' choices. Recovery challenges, second-factor credentials and device/sync cursors need separate designs. This diagram does not claim to cover those future entities. See [traceability](traceability.md).

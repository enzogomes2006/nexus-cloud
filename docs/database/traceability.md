# Requirement traceability

[Index](README.md) · [Decision gaps](decisions.md) · [Planned verification](physical-design.md)

Every ID is listed individually. Mapping to a table means design relevance, not implemented coverage. Planned milestones follow the existing roadmap where specified; additional assignments explicitly say proposed. Gap means the 13-entity core is insufficient or policy is unscheduled. No approved requirement document was edited.

The updated baseline adds ROLE/ACCOUNT JPA repositories, Flyway V1/V2 and PostgreSQL integration tests. Canonical-email concurrency, initial quota and row integrity are verified locally. Public signup and the complete T01–T12 business scenarios remain unimplemented; see [setup](setup.md). UI, infrastructure and operations do not require invented persistence tables.

## Functional requirements

[Authoritative source](../requirements/functional-requirements.md)

| ID | Module | Entities / non-table responsibility | Status / milestone | Expected verification or remaining work |
|---|---|---|---|---|
| RF001 | Identity | ROLE, ACCOUNT | 0.1.0 planned | T01: regular signup and UUID/quota; D01/D05 gates |
| RF002 | Authentication | ACCOUNT, SESSION | 0.2.0 planned | T08: password verification, ACTIVE principal and revocable token |
| RF003 | Authentication | SESSION | 0.2.0 planned | T08: revoked session cannot access metadata |
| RF004 | Profile | ACCOUNT | 0.2.0 planned | Owner-only profile projection; never expose password_hash |
| RF005 | Profile | ACCOUNT | 0.2.0 planned | Validated update; email change still uses E1/UNIQUE and session policy |
| RF006 | Authentication | ACCOUNT, SESSION, AUDIT_LOG | 0.2.0 planned | Password change and session revocation in one transaction |
| RF007 | Recovery | No adequate relation in core | Gap; unscheduled | Design expiring single-use recovery challenges; do not reuse SESSION implicitly |
| RF008 | Account lifecycle | ACCOUNT and owned dependents | Gap; target release unapproved | T05/T10 outline deletion order; confirmation and retention policy still required |
| RF009 | Quota | ACCOUNT, FILE_VERSION, STORAGE_OBJECT, UPLOAD_SESSION | 0.3.0 planned | T03: authoritative sums vs counters; show used, reserved and available distinctly |
| RF010 | Second factor | No adequate relation in core | Gap; unscheduled | Separate credential/challenge/recovery-code design |
| RF011 | Upload | ACCOUNT, FILE, FILE_VERSION, STORAGE_OBJECT, UPLOAD_SESSION | 0.3.0 planned; D12 | T03/T04/T12: admission, verified publication and boundaries |
| RF012 | Download | FILE, FILE_VERSION, STORAGE_OBJECT; grants later | 0.3.0 planned | T07/T08: authorized stream and matching digest |
| RF013 | Listing | FILE, FOLDER; grant relations later | 0.3–0.6 planned | Filter by owner/effective grants and trash before pagination |
| RF014 | Naming | FILE | 0.4.0 planned | T02: destination-aware uniqueness, explicit conflict, D02/D03 |
| RF015 | Deletion | FILE, FILE_VERSION, STORAGE_OBJECT | 0.6.0 planned | T05/T06: no destructive shortcut before trash lifecycle |
| RF016 | Search | FILE, FOLDER; grants later | 0.4.0 planned | T11: authorized name search; substring index needs measured workload |
| RF017 | Organization | FILE, FOLDER | 0.4.0 planned | T02/T08: same-owner move, name conflict and changed inherited access |
| RF018 | Copy | FILE, FILE_VERSION, STORAGE_OBJECT, ACCOUNT | Proposed 0.7.0 | T05: new logical identity, explicit admission and independent quota charge |
| RF019 | Metadata | FILE, FILE_VERSION, STORAGE_OBJECT | 0.3.0 planned | Read authorized size/checksum through current revision; no private key exposure |
| RF020 | Preview | FILE, FILE_VERSION, STORAGE_OBJECT only for originals | Gap; unscheduled | Safe renderer/format policy and derived-object lifecycle are not modeled |
| RF021 | Favorites | No per-account favorite association | Gap; unscheduled | Two recipients need different favorite states; no global file boolean |
| RF022 | Folders | FOLDER, ACCOUNT | 0.4.0 planned | T02: NULL parent with mandatory owner |
| RF023 | Folders | FOLDER | 0.4.0 planned | T02: same-owner parent, no trashed ancestry |
| RF024 | Naming | FOLDER | 0.4.0 planned | T02: active-name uniqueness including root |
| RF025 | Folder lifecycle | FOLDER, FILE and dependent relations | 0.6.0 planned; D06 | T06: atomic subtree trash, leaves-first purge |
| RF026 | Folders | FOLDER | 0.4.0 planned | T02: recursive cycle rejection under concurrent moves |
| RF027 | Navigation | FOLDER, FILE | 0.4–0.5 planned | Root/ancestor traversal and authorized UI breadcrumbs |
| RF028 | Sharing | FILE_SHARE, FILE, ACCOUNT | 0.6.0 planned | T08: one named recipient, owner-controlled grant |
| RF029 | Links | SHARE_LINK, FILE | 0.6.0 planned | T08: random token, stored digest; folder links remain D09 |
| RF030 | Links | SHARE_LINK | 0.6.0 planned | T08: expiry boundary with controllable clock |
| RF031 | Links | SHARE_LINK | 0.6.0 planned | T08: adaptive password hash and throttling |
| RF032 | Sharing | FILE_SHARE, FOLDER_SHARE, SHARE_LINK | 0.6.0 planned | T08: revoke one grant/link; disclose remaining inherited paths |
| RF033 | Authorization | All grants, ACCOUNT, SESSION | 0.6.0 planned; D07 | T08: explicit READ/EDIT matrix, no implicit owner transfer |
| RF034 | Folder sharing | FOLDER_SHARE, FOLDER, ACCOUNT | 0.6.0 planned; D07 | T08: reviewed inheritance and move semantics |
| RF035 | Trash | FILE | 0.6.0 planned | T06: set deleted_at and keep logical charge |
| RF036 | Trash | FILE, FOLDER | 0.6.0 planned | T06: restore only after destination/conflict checks |
| RF037 | Purge | FILE, FILE_VERSION, STORAGE_OBJECT, ACCOUNT | 0.6.0 planned | T05/T07: release logical charge; keep referenced physical bytes |
| RF038 | Purge | FILE, FOLDER and owned dependents | 0.6.0 planned | T06: retryable batch cleanup without early child purge |
| RF039 | History | FILE_VERSION, FILE | 0.7.0 planned | List ordered per-file revisions with authorization |
| RF040 | History | FILE_VERSION, FILE, ACCOUNT | 0.7.0 planned; D04 | T05: restore by new revision; full charge and quota rejection |
| RF041 | Chunk upload | UPLOAD_SESSION, UPLOAD_CHUNK | 0.8.0 planned | T09: unique ordered parts with verified lengths |
| RF042 | Resume | UPLOAD_SESSION, UPLOAD_CHUNK | 0.8.0 planned | T09: authorized missing-part discovery and idempotent retries |
| RF043 | Deduplication | STORAGE_OBJECT, FILE_VERSION | 0.8.0 planned | T07: checksum candidate, byte verification and READY uniqueness |
| RF044 | Integrity | STORAGE_OBJECT, UPLOAD_CHUNK, UPLOAD_SESSION | 0.3/0.8 planned | T04/T09: server digest and assembled-content verification |
| RF045 | Synchronization | Core versions insufficient | Gap; 2.0.0 roadmap | Devices, change cursors, tombstones and conflict protocol need new design |
| RF046 | Activity | AUDIT_LOG, ACCOUNT | Proposed 0.6.0 UI; events from 0.2.0 | T10: authorized subject events with sanitized fields |
| RF047 | Administration | ACCOUNT, ROLE | Proposed 0.6.0 | T08: ADMIN-only account listing, no password/hash projection |
| RF048 | Administration | ACCOUNT, SESSION | Proposed 0.6.0 | T08: ACTIVE check invalidates existing access after suspension |
| RF049 | Administration | ACCOUNT, UPLOAD_SESSION | Proposed 0.6.0 | T03/T05: reject quota below used + reserved |
| RF050 | Metrics | ACCOUNT, STORAGE_OBJECT, FILE_VERSION | 0.9.0 planned | T11: distinguish logical usage, reservations and physical bytes; metrics backend outside schema |
| RF051 | Audit review | AUDIT_LOG, ROLE | 0.9.0 planned; D08 | T10: authorized review, retention and secret exclusion |
| RF052 | Availability | No dedicated core table | Baseline partial; 0.9.0 operations | Static health route exists; scheduled probes and dependency readiness do not |

## Business rules

[Authoritative source](../requirements/business-rules.md)

| ID | Module | Entities / non-table responsibility | Status / milestone | Expected verification or remaining work |
|---|---|---|---|---|
| RN001 | Identity | ACCOUNT | Persistence verified; D05 approved | T01: UNIQUE canonical email arbitrates simultaneous inserts |
| RN002 | Quota | ACCOUNT | Default verified; D01 approved | Q0 equals approved interpretation of 5 GB; no physical preallocation |
| RN003 | Authentication | ACCOUNT, SESSION, UPLOAD_SESSION | 0.3.0 planned | T03/T08: authenticated ACTIVE owner before reserve and finalize |
| RN004 | Ownership | FILE, ACCOUNT | 0.3.0 planned | F08 NOT NULL; immutable owner and same-owner folder FK |
| RN005 | Ownership | FOLDER, ACCOUNT | 0.4.0 planned | F05 NOT NULL; same-owner parent FK |
| RN006 | Quota | ACCOUNT, UPLOAD_SESSION | 0.3.0 planned; D12 | T03: 50 MB free vs two 40 MB reservations |
| RN007 | Trash | FILE; FOLDER proposed | 0.6.0 planned | T06: 30-day deadline, retryable purge; directory policy D06 |
| RN008 | Quota | ACCOUNT, FILE, FILE_VERSION | 0.6.0 planned | T05/T06: trash does not release usage; D04 for historical revisions |
| RN009 | Naming | FILE, FOLDER | 0.4.0 planned | N2 includes destination so same name in different folders is valid |
| RN010 | Conflicts | FILE, FOLDER, UPLOAD_SESSION | 0.3–0.4 planned | T02/T04: explicit decision before overwrite; cancelled prompt changes nothing |
| RN011 | Tree integrity | FOLDER | 0.4.0 planned | T02: self-check plus recursive check after owner lock |
| RN012 | Link access | SHARE_LINK | 0.6.0 planned | T08: deny now >= expires_at |
| RN013 | Sharing | FILE_SHARE, FOLDER_SHARE, SHARE_LINK | 0.6.0 planned | T08: owner revocation; independent grants may remain |
| RN014 | Administration | ROLE, ACCOUNT, SESSION | 0.2.0 foundation; later admin UI | T08: role checks per admin operation; no private-byte privilege implied |
| RN015 | Versions | FILE_VERSION, FILE | 0.3.0 planned | F10 mandatory file; F06 current belongs to same file |
| RN016 | Deduplication | FILE, FILE_VERSION, STORAGE_OBJECT; grants | 0.8.0 planned | T07/T08: object equality never grants access |
| RN017 | Physical lifecycle | STORAGE_OBJECT, FILE_VERSION, UPLOAD_SESSION | 0.3/0.8 planned | T07: object locks, READY guard, references and I/O leases before unlink |
| RN018 | Suspension | ACCOUNT, SESSION and grants | 0.2.0 foundation | T08: current ACTIVE checks; anonymous bearer-link identity limitation disclosed |

## Quality targets

[Authoritative source](../requirements/non-functional-requirements.md)

| ID | Module | Entities / non-table responsibility | Status / milestone | Expected verification or remaining work |
|---|---|---|---|---|
| RNF001 | Performance | Metadata tables; no benchmark table | 0.9.0 target; unmeasured | T11: p95 <= 500 ms with 50 users and recorded workload/hardware |
| RNF002 | Security | ACCOUNT, SHARE_LINK | 0.1/0.6 planned | Inspect synthetic hashes; adaptive salted hashing, never plaintext |
| RNF003 | Transport | No table; deployment configuration | 0.9.0 planned | Verify production HTTPS; no deployment performed |
| RNF004 | Authorization | Ownership and grant relations | Each feature release planned | T08: owner/recipient/outsider matrix for each operation |
| RNF005 | Integrity | STORAGE_OBJECT, UPLOAD_CHUNK | 0.3/0.8 planned | T04/T09: matching download digest plus corrupted sample |
| RNF006 | Availability | No table; monitoring service | 0.9.0 target; unmeasured | T11: scheduled probe successes / scheduled probes; 99.5% monthly target |
| RNF007 | Responsive UI | No table; Vue layouts | 0.5.0 planned | Desktop/mobile workflow tests; UI not implemented |
| RNF008 | Browser support | No table; browser testing | 0.5.0 planned | Chrome, Firefox, Edge smoke tests not executed |
| RNF009 | Architecture | All persistence boundaries | Baseline partial; planned services/repositories | Controller, DTO, entities and repositories exist; business services and future database functions remain planned |
| RNF010 | Automated testing | All feature data | Baseline partial; each future release | Context/health tests preserved; ROLE/ACCOUNT integration tests run locally; full T01–T12 flows remain planned |
| RNF011 | Continuous integration | No database table; backend-ci.yml | Existing workflow inspected | Synchronization PR #5 CI passed; PostgreSQL service added locally; feature workflow execution awaits authorized push |
| RNF012 | Deployment | No table; infrastructure | 0.9.0 planned | Clean Docker deployment not implemented/tested here |
| RNF013 | Observability | AUDIT_LOG partly; metrics outside schema | 0.2/0.9 planned | T07/T10/T11: failed-upload events and service metrics; no runtime evidence |
| RNF014 | Recovery | All metadata plus physical objects | 0.9.0 planned | T11: isolated coherent restore and digest/reference checks |
| RNF015 | Secret hygiene | ACCOUNT, SESSION, SHARE_LINK, AUDIT_LOG | Each release planned | T08/T10: scan synthetic secret markers; no sensitive logs or file contents |

## Acceptance scenarios

[Authoritative source](../requirements/use-cases.md)

| ID | Module | Entities / non-table responsibility | Status / milestone | Expected verification or remaining work |
|---|---|---|---|---|
| UC01 | Identity | ROLE, ACCOUNT | 0.1.0 planned | T01: regular signup, UUID, Q0 free; D01 approved; signup pending |
| UC02 | Identity | ACCOUNT | 0.1.0 planned | T01: exactly one canonical-email insert commits |
| UC03 | Authentication | ACCOUNT, SESSION | 0.2.0 planned | T08: old session denied after sign-out |
| UC04 | Storage | UPLOAD_SESSION, FILE, FILE_VERSION, STORAGE_OBJECT | 0.3.0 planned | T03/T04/T07: exactly L0 bytes round-trip with identical SHA-256 |
| UC05 | Storage | UPLOAD_SESSION, ACCOUNT | 0.3.0 planned | T03/T12: L0+1 rejected with no consumed quota |
| UC06 | Quota concurrency | ACCOUNT, UPLOAD_SESSION | 0.3.0 planned | T03: at most one of competing 40 MB uploads admitted with 50 MB free |
| UC07 | Naming conflict | FILE, FOLDER, UPLOAD_SESSION | 0.3–0.4 planned | T02: cancel same-name conflict; original bytes and quota unchanged |
| UC08 | Folder cycles | FOLDER | 0.4.0 planned | T02: reject move into descendant, including opposing concurrent moves |
| UC09 | Authorization | FILE, ACCOUNT and grants | 0.3/0.6 planned | T08: outsider cannot obtain bytes or private metadata by UUID |
| UC10 | Trash | FILE, FILE_VERSION, STORAGE_OBJECT, ACCOUNT | 0.6.0 planned | T06: one 10 MB revision charged until permanent removal after 30 days |
| UC11 | Links | SHARE_LINK | 0.6.0 planned | T08: revocation or clock expiry denies new authorization |
| UC12 | Deduplication | FILE, FILE_VERSION, STORAGE_OBJECT | 0.8.0 planned | T07: deleting one reference preserves the other owner's content |
| UC13 | Localization/theme | No dedicated core table | 0.5.0 planned UI | Both languages in both themes; filenames unchanged; no UI test executed |

## Coverage boundary

Inventory: 52 RF + 18 RN + 15 RNF + 13 UC = 98 distinct IDs. All are mapped; mapping does not close gaps. Recovery, second factor, favorites and synchronization remain explicit modeling gaps; previews and account-deletion policy also need further design. No test pass count is invented for these planned scenarios.

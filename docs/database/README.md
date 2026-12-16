# Database design

**Status: ROLE and ACCOUNT implemented with PostgreSQL 17; 11 other core entities remain planned.** [Setup and verification](setup.md) distinguishes executed persistence tests from future business features. Existing requirements remain the source of approved behavior.

## Reading order

1. [Conceptual model](conceptual-model.md): purpose, optional participation and cardinalities.
2. [Decision register](decisions.md): approved requirements, recommendations and unresolved choices.
3. [Logical model](logical-model.md): 13 relations, complete columns, keys and deletion actions.
4. [Data dictionary](data-dictionary.md): types, units, nullability, defaults and fictional examples.
5. [Normalization](normalization.md): functional dependencies and intentional redundancy.
6. [Physical design](physical-design.md): transactions, concurrency, query indexes and migration order.
7. [Traceability](traceability.md): all 98 requirement/rule/scenario IDs with honest coverage status.
8. [Persistence setup](setup.md): local configuration, migrations, tests and CI.
9. [Study notebook](../study/aulas-nexus-cloud.md): Portuguese lessons and exercises.

## Status and notation

- Approved = explicitly recorded product requirement; it does not imply implementation.
- Proposed / Dxx = recommendation awaiting review unless explicitly approved in the register. D01/D05 are approved.
- Baseline = observed repository code/workflow, not proof of future database behavior.
- Txx = designed transaction and acceptance scenario, not an executed integration test.
- Fxx = planned FK; PK = primary key; FK = foreign key; UNIQUE = uniqueness constraint.
- Mermaid ends: || exactly one; o| zero or one; |{ one or more; o{ zero or more. Read each endpoint as the count of that entity for one entity at the opposite end.

## Core overview

[Canonical Mermaid source](diagrams/core.mmd). The source and embedded block must stay identical. Smaller domain diagrams in the conceptual model provide readable detail.

```mermaid
erDiagram
    ROLE ||--o{ ACCOUNT : classifies
    ACCOUNT ||--o{ SESSION : opens
    ACCOUNT o|--o{ AUDIT_LOG : initiates
    ACCOUNT o|--o{ AUDIT_LOG : is_subject_of
    ACCOUNT ||--o{ FOLDER : owns
    ACCOUNT ||--o{ FILE : owns
    FOLDER o|--o{ FOLDER : parents
    FOLDER o|--o{ FILE : contains
    FILE ||--|{ FILE_VERSION : has
    FILE o|--|| FILE_VERSION : selects_current
    STORAGE_OBJECT ||--o{ FILE_VERSION : supplies
    ACCOUNT ||--o{ FILE_SHARE : receives
    FILE ||--o{ FILE_SHARE : grants
    ACCOUNT ||--o{ FOLDER_SHARE : receives
    FOLDER ||--o{ FOLDER_SHARE : grants
    FILE o|--o{ SHARE_LINK : link_file_target
    FOLDER o|--o{ SHARE_LINK : link_folder_target
    ACCOUNT ||--o{ UPLOAD_SESSION : starts
    FOLDER o|--o{ UPLOAD_SESSION : destination
    FILE o|--o{ UPLOAD_SESSION : replacement_target
    FILE_VERSION o|--o{ UPLOAD_SESSION : expected_base
    UPLOAD_SESSION o|--o| FILE_VERSION : produces
    UPLOAD_SESSION o|--o{ STORAGE_OBJECT : stages
    UPLOAD_SESSION ||--o{ UPLOAD_CHUNK : receives
```

## Limits and next implementation

The full design is a destination, not the first migration. ROLE and ACCOUNT are the first implemented subset on feature/database-setup; byte-unit and email policies are approved. Registration and authentication are separate future steps. Introduce durable whole-file reservations at 0.3.0 only if D12 is accepted; resumable chunks stay later. Do not rewrite the approved [requirements](../requirements/functional-requirements.md) or [roadmap](../roadmap.md) to silently adopt proposals.

No favorites, recovery-token, second-factor, device or sync-event schema is claimed. UI translation/theme requirements need frontend checks, not an invented table. The static health response does not verify PostgreSQL or disk readiness.

## Verification boundary

Document checks cover local relative links, requirement IDs, column/key consistency, diagram synchronization and Mermaid rendering. Those document checks alone do not prove SQL behavior. The new ROLE/ACCOUNT integration tests and startup checks are recorded in setup.md; no load benchmark or permissions implementation is claimed. The future acceptance scenarios explicitly require database and storage integration tests.

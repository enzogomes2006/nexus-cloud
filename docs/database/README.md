# Database design

**Status: documentation for review, not an implemented schema.** PostgreSQL 17 is the proposed metadata engine. This directory plans 13 core entities across incremental releases. It adds no Java code, database configuration, migration, SQL execution or new business capability. Existing requirements remain the source of approved behavior.

## Reading order

1. [Conceptual model](conceptual-model.md): purpose, optional participation and cardinalities.
2. [Decision register](decisions.md): approved requirements, recommendations and unresolved choices.
3. [Logical model](logical-model.md): 13 relations, complete columns, keys and deletion actions.
4. [Data dictionary](data-dictionary.md): types, units, nullability, defaults and fictional examples.
5. [Normalization](normalization.md): functional dependencies and intentional redundancy.
6. [Physical design](physical-design.md): transactions, concurrency, query indexes and migration order.
7. [Traceability](traceability.md): all 98 requirement/rule/scenario IDs with honest coverage status.
8. [Study notebook](../study/aulas-nexus-cloud.md): Portuguese lessons and exercises.

## Status and notation

- Approved = explicitly recorded product requirement; it does not imply implementation.
- Proposed / Dxx = recommendation awaiting review; examples using it are conditional.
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

The full design is a destination, not the first migration. Implement ROLE and ACCOUNT first on a separate branch after resolving byte-unit and email policies. Introduce durable whole-file reservations at 0.3.0 only if D12 is accepted; resumable chunks stay later. Do not rewrite the approved [requirements](../requirements/functional-requirements.md) or [roadmap](../roadmap.md) to silently adopt proposals.

No favorites, recovery-token, second-factor, device or sync-event schema is claimed. UI translation/theme requirements need frontend checks, not an invented table. The static health response does not verify PostgreSQL or disk readiness.

## Verification boundary

Document checks cover local relative links, requirement IDs, column/key consistency, diagram synchronization and Mermaid rendering. They do not execute SQL, prove lock correctness under load, benchmark indexes, migrate PostgreSQL, or implement permissions. The future acceptance scenarios explicitly require database and storage integration tests.

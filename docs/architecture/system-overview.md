# System overview

[Release plan](../roadmap.md) · [Acceptance scenarios](../requirements/use-cases.md)

The existing Java 25 and Spring Boot backend exposes GET /api/health. Its static UP response reports that the endpoint responds. It does not check database or disk availability.

## Proposed MVP

```mermaid
flowchart TD
  UI["Vue and TypeScript"] --> API["Spring MVC controllers"]
  API --> S["Application services"]
  S --> R["JPA repositories"]
  R --> DB[("PostgreSQL")]
  S --> A["Storage interface"]
  A --> FS["Local disk"]
```

Controllers map HTTP requests to DTOs. Services enforce ownership, permissions and quota. PostgreSQL stores metadata and relationships. A storage interface isolates file operations so later releases can change storage providers.

## First conceptual data model

```mermaid
erDiagram
    ACCOUNT ||--o{ FOLDER : owns
    ACCOUNT ||--o{ FILE : owns
    FOLDER o|--o{ FILE : contains
    FOLDER o|--o{ FOLDER : parents
```

Each account may own zero or more files and folders. A missing parent identifies a root item. Prevent cycles and check the destination owner on moves. Proposed fields include UUID identifiers, unique account email, password hash, role, quota, owner, parent folder, original filename, byte count, digest and storage key.

## Upload consistency

Reserve quota atomically, stream to a temporary location, verify size and digest, then finalize the storage key and mark metadata ready. On failure release reserved space and clean up partial writes. Reconcile interrupted uploads after a crash. Only ready files can be downloaded.

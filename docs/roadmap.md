# Nexus Cloud release plan

[Functional requirements](requirements/functional-requirements.md) · [Quality targets](requirements/non-functional-requirements.md) · [Business rules](requirements/business-rules.md) · [Acceptance scenarios](requirements/use-cases.md) · [Architecture](architecture/system-overview.md)

## Baseline

The repository includes a Spring Boot health endpoint, a JSON response record, automated tests and backend CI. Releases below are planned milestones.

| Milestone | Demonstration |
|---|---|
| 0.1.0 | Register an account in PostgreSQL through a migrated schema. Reject duplicate emails. |
| 0.2.0 | Sign in, sign out and exercise role and ownership checks. |
| 0.3.0 | Upload and retrieve identical bytes on local disk. Enforce quota and file size. |
| 0.4.0 | Organize nested folders, resolve duplicate filenames and reject cycles. |
| 0.5.0 · MVP | Complete the account-to-download workflow in Vue in Portuguese and English with light and dark themes. |
| 0.6.0 | Restore trashed files, share and revoke access. |
| 0.7.0 | Browse and restore versions. |
| 0.8.0 | Resume interrupted transfers and deduplicate content. |
| 0.9.0 | Deploy containers, monitor services and exercise backup recovery. |
| 1.0.0 | Validate the stable deployment against agreed release targets. |
| 2.0.0 | Demonstrate distributed storage and desktop synchronization. |

## MVP walkthrough

Register, sign in, create a folder, upload a file and download it again. Verify the digest. Repeat the download as another user and confirm access is denied. Sign out and verify the previous session is invalid. Track additional capabilities in the functional backlog until scheduled.

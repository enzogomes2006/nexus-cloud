# Business rules

[Release plan](../roadmap.md) · [Scenarios](use-cases.md)

- **RN001** Email addresses must be unique, even under concurrent registration.
- **RN002** Each new account starts with 5 GB of logical quota. Allocation does not reserve disk space.
- **RN003** Uploads require authentication.
- **RN004** Each file has one owner.
- **RN005** Each folder has one owner.
- **RN006** Reject an upload that would exceed the account quota, including concurrent writes.
- **RN007** Retain trashed files for 30 days before automatic removal.
- **RN008** Trashed files count toward quota until permanently deleted.
- **RN009** Different folders may contain files with the same name.
- **RN010** If a filename already exists in the destination, ask the user how to proceed before changing any data.
- **RN011** Reject moves into the folder itself or any descendant.
- **RN012** Deny access through an expired link.
- **RN013** Owners may revoke shares.
- **RN014** Restrict administrative operations to authorized administrators.
- **RN015** Each version belongs to one file.
- **RN016** Deduplication preserves independent access permissions.
- **RN017** Keep shared physical content until its last reference is removed.
- **RN018** Suspended users cannot access their accounts.

## Additional product decisions

Open registration creates a regular user account. The two roles are user and administrator. The MVP limits each file to 100 MB. Store bytes on local disk and use UUIDs for entity identifiers. Offer Portuguese and English with light and dark themes.

## Proposed conventions for testing

Use decimal units (5,000,000,000 bytes per account and 100,000,000 bytes per file). Confirm before implementation. Define case sensitivity for filenames and the treatment of previous versions in quota calculations before adding version history.

# Acceptance scenarios

[Capabilities](functional-requirements.md) · [Rules](business-rules.md) · [Quality targets](non-functional-requirements.md)

| Scenario | Given | When | Expected outcome |
|---|---|---|---|
| UC01 · RF001 | An unused email | A visitor registers | One regular account has a UUID and 5 GB available |
| UC02 · RN001 | Two concurrent requests with the same email | Both attempt registration | Only one account is persisted |
| UC03 · RF002–003 | An active account | The user signs in and then signs out | The old session cannot retrieve private metadata |
| UC04 · RF011–012 | A user with sufficient quota | Upload and download 100 MB | Both SHA-256 values match |
| UC05 · RF011 | Sufficient free space | Upload 100 MB plus one byte | Reject the file without consuming quota |
| UC06 · RN006 | Only 50 MB available | Two 40 MB uploads compete | At most one succeeds and total usage stays within quota |
| UC07 · RN010 | A file named lab.pdf exists | Upload lab.pdf to the same folder and cancel the prompt | The original bytes and quota remain unchanged |
| UC08 · RN011 | B is inside A | Move A into B | Reject the move and preserve the tree |
| UC09 · RNF004 | A private file with no shares | A second user requests its UUID | No file bytes or private metadata are disclosed |
| UC10 · RN007–008 | A 10 MB file | Trash it, then advance the test clock past 30 days and run cleanup | Usage falls by 10 MB only after permanent deletion |
| UC11 · RN012–013 | A working link | Revoke it or advance time past expiry | Subsequent downloads via that link fail |
| UC12 · RN016–017 | Two accounts reference the same content | One permanently deletes its file | The other account can still retrieve its own copy |
| UC13 · UI | A signed-in user | Switch between English and Portuguese in each theme | File actions remain usable and filenames stay unchanged |

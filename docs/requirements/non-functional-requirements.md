# Quality targets and verification

[Release plan](../roadmap.md) · [Scenarios](use-cases.md)

- **RNF001** Metadata reads should reach p95 ≤ 500 ms under 50 concurrent users. Record dataset, hardware and duration before benchmarking.
- **RNF002** Store passwords using a salted adaptive password hash. Inspect test account records.
- **RNF003** Use HTTPS in production. Check public endpoints before release.
- **RNF004** Test each file operation as owner, authorized recipient and outsider.
- **RNF005** Compare SHA-256 digests for uploaded and retrieved bytes. Include a corrupted sample.
- **RNF006** Target 99.5% monthly availability after deployment. Report successful scheduled probes divided by scheduled probes.
- **RNF007** Test key workflows on desktop and phone layouts.
- **RNF008** Run browser smoke tests in Chrome, Firefox and Edge.
- **RNF009** Keep HTTP, business logic and persistence responsibilities separate. Review dependency direction.
- **RNF010** Automate critical success and failure scenarios for each release.
- **RNF011** Run backend verification on pull requests to develop and main. Inspect CI results.
- **RNF012** Support Docker deployment. Start services in a clean environment.
- **RNF013** Record failures and service metrics. Simulate a failed upload and inspect the result.
- **RNF014** Restore a backup in isolation and compare file hashes and metadata.
- **RNF015** Inspect logs for test passwords, tokens and private file contents. None may appear.

# PostgreSQL persistence setup

[Database index](README.md) · [Approved decisions](decisions.md) · [Study lessons 18–27](../study/aulas-nexus-cloud.md)


## Permanent local development — 2026-12-17

The process listening on port 5432 belongs to a separate existing cluster. Authentication was unavailable, so its database names could not be enumerated. Its PostgreSQL 17 data directory and database subdirectories were found and preserved. No passwords, configuration, services or data in that cluster were changed.

Using the existing PostgreSQL 17.12 binaries, a new cluster was initialized at `%LOCALAPPDATA%\NexusCloud\postgresql\data`, listening exclusively on `127.0.0.1:5433`. It uses SCRAM-SHA-256, with no trust entries. `nexus_cloud_dev` is owned by the dedicated login `nexus_dev`, which is neither superuser nor allowed to create databases/roles. A separate `nexus_admin` bootstraps this cluster only.

Credentials are outside the repository: `%LOCALAPPDATA%\NexusCloud\development.env` contains application environment settings; the separate administrative password is in `%LOCALAPPDATA%\NexusCloud\postgresql\admin-password.txt`. The directory ACL grants access only to the current Windows user and SYSTEM. These local files contain secrets: do not display, commit or share them. Application startup does not use the administrative identity.

From the repository root:

```powershell
.\backend\scripts\Start-DevDatabase.ps1
.\backend\scripts\Import-Env.ps1 -Path "$env:LOCALAPPDATA\NexusCloud\development.env"
Set-Location backend
.\mvnw.cmd spring-boot:run
```

The startup script only starts the already provisioned Nexus Cloud cluster. It refuses an occupied port and does not initialize, delete or reset databases. No Windows service or scheduled startup was installed; rerun the first command after a Windows restart. The data directory is persistent even while the server is stopped. For Java debugging in VS Code, use `"envFile": "${env:LOCALAPPDATA}/NexusCloud/development.env"` in the local launch configuration.

To register this existing instance in pgAdmin: choose an arbitrary display name, host `127.0.0.1`, port `5433`, maintenance database `nexus_cloud_dev`, username `nexus_dev`, and enter the password locally. Registering a connection does not create another database. Do not use the cluster administrator for application development.

Observed validation: password login succeeds; passwordless login is rejected. V1/V2 applied successfully to the new development database; two application startups passed Hibernate validation and returned the health JSON. USER/ADMIN were present and accounts was empty. The isolated native test runner also passed all 36 tests after switching it from trust to SCRAM authentication. Existing migrations and application behavior were unchanged.

## Implemented scope

Only `roles` and `accounts` exist, plus Flyway's own history table. This is a persistence foundation, not registration, login or authorization. The health contract is unchanged and still reports static application information.

```mermaid
erDiagram
    ROLE ||--o{ ACCOUNT : classifies
```

`account/` groups the two related entities, enums and repositories under the existing base package. `Account.role` is a lazy, mandatory many-to-one association without cascade: saving/deleting an account must not create/delete a shared role. The read-only `RoleRepository` exposes lookup by code. `AccountRepository` extends `JpaRepository<Account, UUID>` for persistence. No new controller or speculative service layer is introduced.

`@Entity` marks a persisted class; `@Table` selects its table; `@Id` is identity; `@GeneratedValue(UUID)` generates an account UUID v4. `@Enumerated(STRING)` stores meaningful enum names. `@Column` and `@JoinColumn` describe mappings, but Flyway SQL remains the actual schema source. Protected no-argument constructors allow ORM instantiation; normal construction preserves object invariants. No entity is returned by the health API, and no password-hash getter or generated `toString` is added.

## Dependencies and schema ownership

The existing Spring Boot 4.2.0 parent manages versions for Java 25:

| Added dependency | Purpose |
|---|---|
| spring-boot-starter-data-jpa | Repository implementation, Hibernate ORM and JDBC pooling |
| spring-boot-starter-flyway | Flyway auto-configuration and migration engine |
| flyway-database-postgresql (runtime) | PostgreSQL-specific migration support |
| postgresql (runtime) | JDBC driver |
| spring-boot-starter-data-jpa-test (test) | Persistence test support, alongside existing test starters |

The resolved build uses Hibernate 7.4.15.Final, Flyway 12.11.0 and PostgreSQL JDBC 42.7.14. Do not override these individually without compatibility checks. Spring Boot documents [the Flyway starter and database module](https://docs.spring.io/spring-boot/4.2/how-to/data-initialization.html).

`spring.jpa.hibernate.ddl-auto=validate` checks mappings after migrations; it does not create or repair tables and does not prove every CHECK/index exists. Integration tests verify those constraints. `spring.sql.init.mode=never` prevents a second initialization mechanism. Flyway clean is disabled and automatic baseline is disabled: an unexpected existing schema requires investigation. Never edit a migration after it has been applied to a shared environment; add another version. `open-in-view=false` keeps database access out of response serialization.

| Migration | Contents |
|---|---|
| [V1](../../backend/src/main/resources/db/migration/V1__create_roles.sql) | UUID roles, unique allowed codes USER/ADMIN, creation timestamp, immutable identity/creation guard and two stable seeds |
| [V2](../../backend/src/main/resources/db/migration/V2__create_accounts.sql) | UUID accounts, mandatory role FK with RESTRICT, canonical email and unique index, hash/profile/status, quota ledger and timestamps; role FK index and update trigger |

PK and UNIQUE already supply indexes. `ix_accounts_role_id` supports role references and later filtering; it is not evidence of measured performance. PostgreSQL enforces nonnegative counters and `used <= quota AND reserved <= quota - used`, avoiding addition overflow. The initial quota is exactly 5,000,000,000 bytes (D01). Upload accounting and the future 100,000,000-byte file ceiling are not implemented.

D05 canonicalization trims outer ASCII whitespace, lowercases using `Locale.ROOT`, preserves dots/+tags and rejects non-ASCII input. `@Email` validates syntax on persistence; the database CHECK rejects noncanonical printable ASCII and UNIQUE resolves races. Repository email lookups expect canonical input. No provider-specific rewriting or international mailbox support is claimed.

`password_hash` accepts a pre-encoded adaptive hash. Password encoding/verification belongs to the future signup/authentication service. Synthetic test strings exercise storage only; they are not valid production credentials or hashing verification. SQL only rejects an empty hash; it does not prove cryptographic strength. Do not pass raw passwords to the entity. JDBC error details are suppressed to avoid row-content leakage; keep SQL parameter logging disabled.

Timestamps use database instants (`timestamptz`, mapped to `Instant`). Defaults fill creation values; the account BEFORE UPDATE trigger advances `updated_at` even for direct SQL. Hibernate `@Generated` reads database-generated values after inserts/updates. Separate triggers reject changes to identity and creation time. No distributed clock monotonicity guarantee is claimed.

## Existing PostgreSQL and development provisioning

The installed binaries inspected report 17.12 and the existing loopback server responds on port 5432. Querying that existing server's version required credentials that were unavailable; no authentication setting or existing database was changed. The isolated validation server independently reported PostgreSQL 17.12.

To inspect your development instance, with PostgreSQL tools on PATH:

```powershell
pg_isready -h 127.0.0.1 -p 5433
psql -X -h 127.0.0.1 -p 5433 -U nexus_dev -W -d nexus_cloud_dev
```

In psql, run `SHOW server_version;` and `SHOW port;`. If you need a NEW development database, an administrator can run the following only after checking that these names are unused. Stop and inspect if either already exists; do not drop/recreate it:

```sql
CREATE ROLE nexus_dev LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE;
\password nexus_dev
CREATE DATABASE nexus_cloud_dev OWNER nexus_dev ENCODING 'UTF8';
```

`\password` prompts without embedding a secret in SQL history. The development owner can migrate its own new database; production should separate migration ownership from a restricted runtime role, with reviewed grants. Production/TLS/deployment configuration is outside this stage. The initial validation did not provision development. The subsequent 2026-12-17 setup above created an isolated permanent cluster without changing the existing instance.

## Environment and profiles on Windows

Copy [backend/.env.example](../../backend/.env.example) to `backend/.env` **only if your local file does not already exist**. Replace fictional values locally. `.env` is ignored, and `.env.example` is explicitly allowed by the existing root ignore rules. Spring Boot does not automatically read dotenv files.

From the repository root:

```powershell
.\backend\scripts\Import-Env.ps1
Set-Location backend
.\mvnw.cmd spring-boot:run
```

The [loader](../../backend/scripts/Import-Env.ps1) sets process environment variables without executing or printing their values. Its format is literal `NAME=value`, without quotes, `export`, interpolation or inline comments. `=` inside values is preserved. Variables are inherited only by processes started from that terminal; opening a different terminal requires loading again. Do not use `setx` for project secrets. Never print the whole environment or commit `.env`.

Default configuration requires `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`. Select `SPRING_PROFILES_ACTIVE=dev` for development; it defaults to `jdbc:postgresql://127.0.0.1:5433/nexus_cloud_dev` and a smaller pool, never a password. An explicit `DB_URL` overrides this fallback. The base profile still requires `DB_URL`. Tests explicitly select the `test` profile and use only `TEST_DB_*`; no fallback to development credentials exists. `TEST_DB_PASSWORD` is generated by the native runner; only the ephemeral GitHub service currently uses an empty password with trust authentication.

For VS Code, open the repository root and merge this entry into your **local ignored** `.vscode/launch.json`; preserve existing entries:

```json
{
  "type": "java",
  "name": "Nexus Cloud (dev)",
  "request": "launch",
  "mainClass": "io.github.enzogomes2006.nexuscloud.NexusCloudApplication",
  "cwd": "${workspaceFolder}/backend",
  "envFile": "${workspaceFolder}/backend/.env"
}
```

This is one item in the `configurations` array. Java's debugger supports [`envFile`](https://code.visualstudio.com/docs/java/java-debugging). For the Test Explorer, set `java.test.config` with an `envFile` pointing to a local file containing `TEST_DB_*`; see [VS Code Java testing](https://code.visualstudio.com/docs/java/java-testing). The test database must already be running. The native runner below is simpler for a complete disposable verification.

Development uses port 5433. The optional manual test example uses port 5434; the native runner chooses a temporary free port, and GitHub CI uses its isolated service on port 5432. These are separate instances; do not globally replace ports across test or CI configuration.

## Isolated PostgreSQL tests

From the repository root, using installed PostgreSQL 17 binaries:

```powershell
.\backend\scripts\Test-Postgres.ps1 -SmokeTest
```

For another installation location, pass `-PostgresBin '<your PostgreSQL bin directory>'` or set `PG_BIN`. The script checks executables, creates a unique temporary cluster, chooses a free loopback port, creates `nexus_cloud_test`, runs `mvnw.cmd --batch-mode clean verify`, and stops only its own processes in `finally`. Logs/data are retained at the printed temporary path for diagnosis; it does not delete existing databases or recursively remove directories.

The native disposable cluster now uses SCRAM-SHA-256 with a generated password stored in a temporary directory restricted to the current Windows user and SYSTEM. It listens on loopback only. Its credentials are passed through process environment variables, without printing them. The script restores previous process environment values. A rare race for its free port causes failure, not fallback to another server.

Alternatively, provision a separate empty local PostgreSQL database named exactly `nexus_cloud_test`, set `TEST_DB_URL`, `TEST_DB_USERNAME`, `TEST_DB_PASSWORD`, then run inside `backend`:

```powershell
.\mvnw.cmd --batch-mode clean verify
```

The test initializer rejects development/remote URLs and URL parameters before Flyway runs. It creates a random `nexus_test_<uuid>` schema per JVM; it does not reuse or clean existing schemas. Most test writes roll back. The concurrent uniqueness test commits only synthetic rows in that fresh schema. Retained test schemas can consume space; any future cleanup must explicitly target disposable data, never development data. No H2 substitute, disabled assertion or skipped database test is used.

Coverage includes Flyway versions/checksums, the exact table subset and two seeds, account UUID/mapping/role/defaults, hash storage, email canonicalization/syntax/dots/+tags, concurrent uniqueness, FK integrity, quota boundaries/overflow, allowed values, immutable IDs/creation times and timestamp updates through JPA and direct SQL. Context and MockMvc tests are preserved. `-SmokeTest` additionally starts the packaged application twice against a separate new `nexus_cloud_smoke` database and checks `/api/health`, proving first migration and restart reuse.

## GitHub Actions

Update 2026-12-17: the authorized feature push triggered [Backend CI](https://github.com/enzogomes2006/nexus-cloud/actions/runs/49985973748), which completed successfully for commit `2d6bd8e` with PostgreSQL. The older verification record below describes the earlier local-only stage. No merge was performed.

The [workflow](../../.github/workflows/backend-ci.yml) preserves its triggers, Java 25 Temurin, Maven cache, read-only repository permission, Linux wrapper permission and `clean verify` command. It adds a disposable `postgres:17` service, loopback port mapping, readiness health check and `TEST_DB_*` variables. No repository secret is required for this synthetic trust-authenticated container. The service is destroyed with the hosted job; never copy this authentication setting to deployment. See [GitHub service container documentation](https://docs.github.com/en/actions/tutorials/use-containerized-services/create-postgresql-service-containers).

## Verification record and limitations

Observed on 2026-12-15:

- Main/develop synchronization PR #5 merged after Backend CI success; local develop fast-forwarded to `25f4b9b` and its tree matched main. The feature branch was created there.
- Native PostgreSQL 17.12 ran in a new cluster; no existing database was changed.
- `mvnw.cmd --batch-mode clean verify`: **BUILD SUCCESS**, 36 tests, 0 failures, 0 errors, 0 skipped (28 persistence, 6 isolation guards, 1 context, 1 MockMvc).
- V1/V2 applied successfully in the test schema and new smoke database. Two packaged-application startups returned the unchanged health JSON; the second reused the migration history. Smoke data contained USER/ADMIN and zero accounts.
- `actionlint` accepted the updated workflow locally. Feature CI has not run remotely.
- A Windows process-handle hang in the native runner was corrected with a separately launched control process. One newly written assertion initially expected a wrapped validation exception; the actual exception was direct. The assertion was corrected without weakening validation, and the full suite passed afterward.
- Prior study lessons 01–17 were preserved. Lessons 18–27 describe this implementation. Local execution cannot establish that the new workflow passed on GitHub before an authorized push. The health response is static; success is evidence of HTTP availability, not a runtime dependency-readiness endpoint. Full signup, password hashing, login, session handling, uploads, quotas across files and 11 later tables remain future work.

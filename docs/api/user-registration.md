# User registration API

## Scope

This document describes the first public write endpoint of the Nexus Cloud API. It registers an account without enabling authentication, login, JWT, or authorization middleware.

## Endpoint

`POST /api/auth/register`

Request body:

```json
{
  "displayName": "Reader",
  "email": "reader+tag@example.invalid",
  "password": "a password with spaces"
}
```

The request accepts only the fields above. Client-controlled `role`, `status`, and `quotaBytes` fields are ignored by the DTO and never influence persistence.

Validation rules:

- `displayName` is required and has at most 100 characters.
- `email` is required, ASCII, syntactically valid, trimmed at both ends, and lowercased with `Locale.ROOT`. Dots and `+tags` are preserved.
- `password` is required and has 15 to 128 characters. Spaces and printable special characters are valid.

## Successful response

The endpoint returns `201 Created`:

```json
{
  "id": "7d8a2a2b-ec47-4b47-8eb4-fde72a53d90a",
  "displayName": "Reader",
  "email": "reader+tag@example.invalid",
  "role": "USER",
  "status": "ACTIVE",
  "quotaBytes": 5000000000,
  "usedBytes": 0
}
```

The response is a DTO record. It never serializes the entity or the raw password/hash.

## Error contract

Errors use RFC 9457 `ProblemDetail` JSON:

- `400 Bad Request`: invalid fields or malformed JSON. Field validation details are returned only for validation failures.
- `409 Conflict`: the canonical e-mail is already registered, including a concurrent unique-key conflict.
- `500 Internal Server Error`: unexpected or non-email integrity failures use a generic detail and do not expose SQL, stack traces, hashes, or credentials.

Only the database constraint named `uq_accounts_email` is translated to `409`; other integrity failures remain server errors.

## Implementation notes

`AuthController` handles HTTP, `RegistrationService` owns the transaction and registration rules, repositories access persistence, and `PasswordEncoderConfig` exposes Argon2id through `spring-security-crypto`. `RegisterRequest.toString()` redacts the password so routine diagnostics cannot expose it. Spring Security authentication is intentionally not enabled in this stage.

The service performs an early duplicate check for a clear domain error, but the database unique constraint remains authoritative for concurrent requests. The fixed `USER` role, `ACTIVE` status, initial decimal quota of 5,000,000,000 bytes, zero counters, and UUID identity are assigned by the server/entity model.

## Verification

Unit, MVC, and PostgreSQL integration tests cover validation, normalization, duplicate and concurrent registration, Argon2 verification, DTO secrecy, server-controlled defaults, migrations, and the existing health endpoint. The test runner uses an isolated PostgreSQL cluster and schema; it never uses the development database.

package io.github.enzogomes2006.nexuscloud.account;

import java.sql.SQLException;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import io.github.enzogomes2006.nexuscloud.support.PostgresTestInitializer;
import jakarta.persistence.EntityManager;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.PlatformTransactionManager;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@ActiveProfiles("test")
@ContextConfiguration(initializers = PostgresTestInitializer.class)
@Transactional
class AccountPersistenceTest {
    // Synthetic storage fixture, never an actual user's credential or a password-encoder test.
    private static final String HASH = "$argon2id$v=19$m=65536,t=3,p=1$c3ludGhldGlj$c3ludGhldGlj";

    @Autowired AccountRepository accounts;
    @Autowired RoleRepository roles;
    @Autowired EntityManager entityManager;
    @Autowired JdbcTemplate jdbc;
    @Autowired Flyway flyway;
    @Autowired PlatformTransactionManager transactionManager;

    @Test
    void migrationsAreValidAndOnlyCreateTheRequestedCore() {
        flyway.validate();
        assertThat(flyway.info().pending()).isEmpty();
        assertThat(jdbc.queryForList("SELECT version FROM flyway_schema_history WHERE version IS NOT NULL AND success ORDER BY installed_rank", String.class))
                .containsExactly("1", "2");
        assertThat(jdbc.queryForList("SELECT tablename FROM pg_tables WHERE schemaname = current_schema()", String.class))
                .containsExactlyInAnyOrder("roles", "accounts", "flyway_schema_history");
        assertThat(jdbc.queryForList("SELECT code FROM roles ORDER BY code", String.class))
                .containsExactly("ADMIN", "USER");
        assertThat(roles.findByCode(RoleCode.ADMIN)).isPresent();
    }

    @Test
    void savesAndReloadsAccountWithRoleUuidDefaultsAndEncodedHash() {
        Account account = accounts.saveAndFlush(new Account(userRole(), "  Reader+Tag@EXAMPLE.invalid\t", HASH, "Reader"));
        UUID id = account.getId();
        assertThat(id.version()).isEqualTo(4);
        entityManager.clear();
        Account saved = accounts.findByEmail("reader+tag@example.invalid").orElseThrow();
        assertThat(saved.getId()).isEqualTo(id);
        assertThat(saved.getRole().getCode()).isEqualTo(RoleCode.USER);
        assertThat(saved.getStatus()).isEqualTo(AccountStatus.ACTIVE);
        assertThat(saved.getQuotaBytes()).isEqualTo(5_000_000_000L);
        assertThat(saved.getUsedBytes()).isZero();
        assertThat(saved.getReservedBytes()).isZero();
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getUpdatedAt()).isEqualTo(saved.getCreatedAt());
        assertThat(jdbc.queryForObject("SELECT password_hash FROM accounts WHERE id = ?", String.class, id)).isEqualTo(HASH);
    }

    @Test
    void databaseDefaultsAgreeWithJavaDefaults() {
        UUID id = insertAccount("defaults@example.invalid", userRole().getId());
        assertThat(jdbc.queryForObject("SELECT quota_bytes FROM accounts WHERE id = ?", Long.class, id)).isEqualTo(Account.INITIAL_QUOTA_BYTES);
        assertThat(jdbc.queryForObject("SELECT status FROM accounts WHERE id = ?", String.class, id)).isEqualTo("ACTIVE");
        assertThat(jdbc.queryForObject("SELECT used_bytes + reserved_bytes FROM accounts WHERE id = ?", Long.class, id)).isZero();
    }

    @Test
    void databaseUpdatesTimestampForJpaAndDirectSql() {
        Account account = accounts.saveAndFlush(new Account(userRole(), "clock@example.invalid", HASH, "Before"));
        Instant created = account.getCreatedAt();
        account.changeDisplayName("After");
        accounts.flush();
        assertThat(account.getCreatedAt()).isEqualTo(created);
        assertThat(account.getUpdatedAt()).isAfter(created);
        Instant updated = account.getUpdatedAt();
        jdbc.update("UPDATE accounts SET display_name = ? WHERE id = ?", "SQL", account.getId());
        entityManager.refresh(account);
        assertThat(account.getUpdatedAt()).isAfterOrEqualTo(updated);
        assertThat(account.getCreatedAt()).isEqualTo(created);
    }

    @ParameterizedTest
    @ValueSource(strings = {"Reader@example.invalid", " reader@example.invalid", "reader@example.invalid ", "réader@example.invalid", ""})
    void rejectsNonCanonicalEmailEvenOutsideJpa(String email) {
        assertSqlState("23514", () -> insertAccount(email, userRole().getId()));
    }

    @Test
    void preservesDotsAndPlusTags() {
        accounts.save(new Account(userRole(), "first.last@example.invalid", HASH, "Reader"));
        accounts.save(new Account(userRole(), "firstlast@example.invalid", HASH, "Reader"));
        accounts.saveAndFlush(new Account(userRole(), "first.last+tag@example.invalid", HASH, "Reader"));
        assertThat(accounts.findByEmail("first.last+tag@example.invalid")).isPresent();
    }

    @Test
    void rejectsInternationalEmailBeforePersistence() {
        assertThatThrownBy(() -> new Account(userRole(), "réader@example.invalid", HASH, "Reader"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsMalformedMailboxInJpa() {
        Account account = new Account(userRole(), "not-an-email", HASH, "Reader");
        assertThatThrownBy(() -> accounts.saveAndFlush(account))
                .isInstanceOf(jakarta.validation.ConstraintViolationException.class);
    }

    @ParameterizedTest
    @CsvSource({"-1,0,0", "10,-1,0", "10,0,-1", "10,11,0", "10,6,5", "9223372036854775807,9223372036854775807,1"})
    void rejectsInvalidOrOverflowingQuota(long quota, long used, long reserved) {
        UUID id = insertAccount("quota@example.invalid", userRole().getId());
        assertSqlState("23514", () -> jdbc.update("UPDATE accounts SET quota_bytes=?, used_bytes=?, reserved_bytes=? WHERE id=?", quota, used, reserved, id));
    }

    @Test
    void acceptsExactQuotaBoundary() {
        UUID id = insertAccount("boundary@example.invalid", userRole().getId());
        assertThat(jdbc.update("UPDATE accounts SET used_bytes=4999999999, reserved_bytes=1 WHERE id=?", id)).isEqualTo(1);
    }

    @Test
    void rejectsUnknownRole() {
        assertSqlState("23503", () -> insertAccount("orphan@example.invalid", UUID.randomUUID()));
    }

    @Test
    void preventsDeletingAReferencedRole() {
        UUID roleId = userRole().getId();
        insertAccount("role@example.invalid", roleId);
        assertSqlState("23503", () -> jdbc.update("DELETE FROM roles WHERE id=?", roleId));
    }

    @ParameterizedTest
    @ValueSource(strings = {"id = '00000000-0000-4000-8000-000000000001'", "created_at = created_at + interval '1 second'"})
    void rejectsIdentityOrCreationTimeChanges(String assignment) {
        UUID id = insertAccount("immutable@example.invalid", userRole().getId());
        assertSqlState("23514", () -> jdbc.update("UPDATE accounts SET " + assignment + " WHERE id=?", id));
    }

    @ParameterizedTest
    @ValueSource(strings = {"status = 'UNKNOWN'", "display_name = ''", "password_hash = ''"})
    void rejectsInvalidRowValues(String assignment) {
        UUID id = insertAccount("row@example.invalid", userRole().getId());
        assertSqlState("23514", () -> jdbc.update("UPDATE accounts SET " + assignment + " WHERE id=?", id));
    }

    @Test
    void rejectsUnknownRoleCode() {
        assertSqlState("23514", () -> jdbc.update("INSERT INTO roles(id,code) VALUES (?, 'OWNER')", UUID.randomUUID()));
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void concurrentCaseVariantsCommitExactlyOneAccount() throws Exception {
        String suffix = UUID.randomUUID() + "@example.invalid";
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var first = executor.submit(() -> concurrentInsert("Reader" + suffix, ready, start));
            var second = executor.submit(() -> concurrentInsert("reader" + suffix, ready, start));
            try {
                assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
            } finally {
                start.countDown();
            }
            assertThat(first.get(20, TimeUnit.SECONDS) + second.get(20, TimeUnit.SECONDS)).isEqualTo(1);
        }
        assertThat(jdbc.queryForObject("SELECT count(*) FROM accounts WHERE email=?", Long.class,
                Account.canonicalizeEmail("reader" + suffix))).isEqualTo(1L);
    }

    private int concurrentInsert(String email, CountDownLatch ready, CountDownLatch start) throws Exception {
        ready.countDown();
        if (!start.await(10, TimeUnit.SECONDS)) throw new IllegalStateException("Concurrent test timed out");
        try {
            new TransactionTemplate(transactionManager).executeWithoutResult(status ->
                    accounts.saveAndFlush(new Account(userRole(), email, HASH, "Concurrent reader")));
            return 1;
        } catch (RuntimeException failure) {
            assertThat(sqlState(failure)).isEqualTo("23505");
            return 0;
        }
    }

    private Role userRole() { return roles.findByCode(RoleCode.USER).orElseThrow(); }

    private UUID insertAccount(String email, UUID roleId) {
        UUID id = UUID.randomUUID();
        jdbc.update("INSERT INTO accounts (id, role_id, email, password_hash, display_name) VALUES (?, ?, ?, ?, ?)",
                id, roleId, email, HASH, "Reader");
        return id;
    }

    private void assertSqlState(String expected, Runnable operation) {
        RuntimeException failure = assertThrows(RuntimeException.class, operation::run);
        assertThat(sqlState(failure)).isEqualTo(expected);
    }

    private String sqlState(Throwable failure) {
        for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
            if (cause instanceof SQLException sql) return sql.getSQLState();
        }
        throw new AssertionError("Expected a PostgreSQL integrity error", failure);
    }
}

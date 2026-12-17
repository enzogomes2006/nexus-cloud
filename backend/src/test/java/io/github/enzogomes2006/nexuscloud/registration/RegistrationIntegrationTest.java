package io.github.enzogomes2006.nexuscloud.registration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import io.github.enzogomes2006.nexuscloud.account.Account;
import io.github.enzogomes2006.nexuscloud.account.AccountRepository;
import io.github.enzogomes2006.nexuscloud.account.AccountStatus;
import io.github.enzogomes2006.nexuscloud.account.RoleCode;
import io.github.enzogomes2006.nexuscloud.dto.RegisterRequest;
import io.github.enzogomes2006.nexuscloud.dto.RegisterResponse;
import io.github.enzogomes2006.nexuscloud.support.PostgresTestInitializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
@ActiveProfiles("test")
@ContextConfiguration(initializers = PostgresTestInitializer.class)
class RegistrationIntegrationTest {
    @Autowired WebApplicationContext webApplicationContext;
    @Autowired AccountRepository accounts;
    @Autowired RegistrationService registrationService;
    @Autowired PasswordEncoder passwordEncoder;
    @Autowired JdbcTemplate jdbc;

    @Test
    void registersAccountThroughHttpAndPersistsArgonHash() throws Exception {
        String email = uniqueEmail("Reader+Tag");
        String password = "password with spaces!";

        mockMvc().perform(post("/api/auth/register")
                        .contentType("application/json")
                        .content("{\"displayName\":\"Reader\",\"email\":\"  " + email.toUpperCase()
                                + " \",\"password\":\"" + password + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.email").value(email.toLowerCase()))
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.quotaBytes").value(5_000_000_000L))
                .andExpect(jsonPath("$.usedBytes").value(0))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());

        Account account = accounts.findByEmail(email.toLowerCase()).orElseThrow();
        assertThat(account.getStatus()).isEqualTo(AccountStatus.ACTIVE);
        assertThat(jdbc.queryForObject("SELECT r.code FROM roles r JOIN accounts a ON a.role_id = r.id WHERE a.id = ?",
                String.class, account.getId())).isEqualTo(RoleCode.USER.name());
        assertThat(account.getQuotaBytes()).isEqualTo(Account.INITIAL_QUOTA_BYTES);
        assertThat(account.getUsedBytes()).isZero();
        assertThat(account.getReservedBytes()).isZero();
        assertThat(passwordEncoder.matches(password, readHash(account.getId()))).isTrue();
    }

    @Test
    void duplicateCanonicalEmailReturnsConflict() throws Exception {
        String email = uniqueEmail("duplicate");
        String body = "{\"displayName\":\"Reader\",\"email\":\"" + email
                + "\",\"password\":\"123456789012345\"}";
        mockMvc().perform(post("/api/auth/register").contentType("application/json").content(body))
                .andExpect(status().isCreated());

        mockMvc().perform(post("/api/auth/register").contentType("application/json")
                        .content(body.replace(email, "  " + email.toUpperCase() + " ")))
                .andExpect(status().isConflict());
    }

    @Test
    void ignoresClientControlledRoleStatusAndQuota() throws Exception {
        String email = uniqueEmail("controlled");
        mockMvc().perform(post("/api/auth/register").contentType("application/json")
                        .content("{\"displayName\":\"Reader\",\"email\":\"" + email
                                + "\",\"password\":\"123456789012345\",\"role\":\"ADMIN\","
                                + "\"status\":\"SUSPENDED\",\"quotaBytes\":1}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.quotaBytes").value(5_000_000_000L));

        Account account = accounts.findByEmail(email).orElseThrow();
        assertThat(jdbc.queryForObject("SELECT r.code FROM roles r JOIN accounts a ON a.role_id = r.id WHERE a.id = ?",
                String.class, account.getId())).isEqualTo(RoleCode.USER.name());
        assertThat(account.getStatus()).isEqualTo(AccountStatus.ACTIVE);
        assertThat(account.getQuotaBytes()).isEqualTo(Account.INITIAL_QUOTA_BYTES);
    }

    @Test
    void concurrentCanonicalVariantsCreateExactlyOneAccount() throws Exception {
        String email = uniqueEmail("concurrent");
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var tasks = List.of(
                    executor.submit(() -> registerConcurrently(email, ready, start)),
                    executor.submit(() -> registerConcurrently(" " + email.toUpperCase() + " ", ready, start)));
            assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
            start.countDown();
            List<RegisterResponse> successes = new ArrayList<>();
            for (var task : tasks) {
                try {
                    RegisterResponse response = task.get(20, TimeUnit.SECONDS);
                    if (response != null) successes.add(response);
                } catch (java.util.concurrent.ExecutionException exception) {
                    assertThat(exception.getCause()).isInstanceOf(DuplicateEmailException.class);
                }
            }
            assertThat(successes).hasSize(1);
        }
        assertThat(accounts.findByEmail(email).isPresent()).isTrue();
    }

    private RegisterResponse registerConcurrently(String email, CountDownLatch ready, CountDownLatch start)
            throws Exception {
        ready.countDown();
        if (!start.await(10, TimeUnit.SECONDS)) throw new IllegalStateException("Concurrent test timed out");
        return registrationService.register(new RegisterRequest("Concurrent reader", email, "123456789012345"));
    }

    private MockMvc mockMvc() {
        return MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
    }

    private String uniqueEmail(String prefix) {
        return prefix + "." + UUID.randomUUID() + "@example.invalid";
    }

    private String readHash(UUID id) {
        return jdbc.queryForObject("SELECT password_hash FROM accounts WHERE id = ?", String.class, id);
    }
}

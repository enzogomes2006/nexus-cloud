package io.github.enzogomes2006.nexuscloud.registration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.lenient;

import java.sql.SQLException;
import java.util.Optional;
import java.util.UUID;

import io.github.enzogomes2006.nexuscloud.account.Account;
import io.github.enzogomes2006.nexuscloud.account.AccountRepository;
import io.github.enzogomes2006.nexuscloud.account.Role;
import io.github.enzogomes2006.nexuscloud.account.RoleCode;
import io.github.enzogomes2006.nexuscloud.account.RoleRepository;
import io.github.enzogomes2006.nexuscloud.dto.RegisterRequest;
import io.github.enzogomes2006.nexuscloud.dto.RegisterResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class RegistrationServiceTest {
    private static final String HASH = "$argon2id$v=19$m=65536,t=3,p=1$test$test";

    @Mock AccountRepository accountRepository;
    @Mock RoleRepository roleRepository;
    @Mock PasswordEncoder passwordEncoder;
    @Mock Role userRole;
    private RegistrationService service;

    @BeforeEach
    void setUp() {
        service = new RegistrationService(accountRepository, roleRepository, passwordEncoder);
        lenient().when(userRole.getCode()).thenReturn(RoleCode.USER);
        lenient().when(roleRepository.findByCode(RoleCode.USER)).thenReturn(Optional.of(userRole));
        lenient().when(passwordEncoder.encode("a long password with spaces" )).thenReturn(HASH);
        lenient().when(accountRepository.saveAndFlush(any(Account.class))).thenAnswer(invocation -> {
            Account account = invocation.getArgument(0);
            return account;
        });
    }

    @Test
    void registersWithUserRoleAndCanonicalEmail() {
        RegisterResponse response = service.register(new RegisterRequest(
                "Reader", " Reader+tag@Example.invalid ", "a long password with spaces"));

        ArgumentCaptor<Account> captor = ArgumentCaptor.forClass(Account.class);
        verify(accountRepository).saveAndFlush(captor.capture());
        Account saved = captor.getValue();
        assertThat(saved.getEmail()).isEqualTo("reader+tag@example.invalid");
        assertThat(saved.getRole()).isSameAs(userRole);
        assertThat(saved.getQuotaBytes()).isEqualTo(Account.INITIAL_QUOTA_BYTES);
        assertThat(saved.getUsedBytes()).isZero();
        assertThat(response.email()).isEqualTo(saved.getEmail());
    }

    @Test
    void rejectsKnownDuplicateBeforeEncoding() {
        Account existing = org.mockito.Mockito.mock(Account.class);
        when(accountRepository.findByEmail("reader@example.invalid")).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> service.register(new RegisterRequest(
                "Reader", "Reader@example.invalid", "a long password with spaces")))
                .isInstanceOf(DuplicateEmailException.class);
        verify(passwordEncoder, org.mockito.Mockito.never()).encode(any());
    }

    @Test
    void translatesOnlyTheEmailUniqueConstraint() {
        SQLException sql = new SQLException("duplicate key uq_accounts_email", "23505");
        when(accountRepository.saveAndFlush(any(Account.class)))
                .thenThrow(new DataIntegrityViolationException("duplicate", sql));

        assertThatThrownBy(() -> service.register(new RegisterRequest(
                "Reader", "reader@example.invalid", "a long password with spaces")))
                .isInstanceOf(DuplicateEmailException.class);
    }
}

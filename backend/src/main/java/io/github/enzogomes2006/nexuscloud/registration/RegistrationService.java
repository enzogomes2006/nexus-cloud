package io.github.enzogomes2006.nexuscloud.registration;

import java.sql.SQLException;

import io.github.enzogomes2006.nexuscloud.account.Account;
import io.github.enzogomes2006.nexuscloud.account.AccountRepository;
import io.github.enzogomes2006.nexuscloud.account.Role;
import io.github.enzogomes2006.nexuscloud.account.RoleCode;
import io.github.enzogomes2006.nexuscloud.account.RoleRepository;
import io.github.enzogomes2006.nexuscloud.dto.RegisterRequest;
import io.github.enzogomes2006.nexuscloud.dto.RegisterResponse;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RegistrationService {
    private final AccountRepository accountRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    public RegistrationService(AccountRepository accountRepository,
                               RoleRepository roleRepository,
                               PasswordEncoder passwordEncoder) {
        this.accountRepository = accountRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public RegisterResponse register(RegisterRequest request) {
        String email = Account.canonicalizeEmail(request.email());
        if (accountRepository.findByEmail(email).isPresent()) {
            throw new DuplicateEmailException();
        }

        Role userRole = roleRepository.findByCode(RoleCode.USER)
                .orElseThrow(() -> new IllegalStateException("USER role is not configured"));
        Account account = new Account(
                userRole,
                email,
                passwordEncoder.encode(request.password()),
                request.displayName()
        );

        try {
            return RegisterResponse.from(accountRepository.saveAndFlush(account));
        } catch (DataIntegrityViolationException exception) {
            if (isEmailUniqueViolation(exception)) {
                throw new DuplicateEmailException();
            }
            throw exception;
        }
    }

    private boolean isEmailUniqueViolation(Throwable failure) {
        for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
            if (cause instanceof SQLException sqlException
                    && "23505".equals(sqlException.getSQLState())
                    && sqlException.getMessage() != null
                    && sqlException.getMessage().contains("uq_accounts_email")) {
                return true;
            }
        }
        return false;
    }
}

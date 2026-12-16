package io.github.enzogomes2006.nexuscloud.account;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AccountRepository extends JpaRepository<Account, UUID> {
    // The caller must use Account.canonicalizeEmail before lookup.
    Optional<Account> findByEmail(String email);
}

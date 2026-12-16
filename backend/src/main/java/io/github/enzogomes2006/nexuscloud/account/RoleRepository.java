package io.github.enzogomes2006.nexuscloud.account;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

// Reference data is managed by migrations; expose only the lookup we need.
public interface RoleRepository extends Repository<Role, UUID> {
    Optional<Role> findByCode(RoleCode code);
}

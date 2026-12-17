package io.github.enzogomes2006.nexuscloud.dto;

import java.util.UUID;

import io.github.enzogomes2006.nexuscloud.account.Account;

public record RegisterResponse(
        UUID id,
        String displayName,
        String email,
        String role,
        String status,
        long quotaBytes,
        long usedBytes
) {
    public static RegisterResponse from(Account account) {
        return new RegisterResponse(
                account.getId(),
                account.getDisplayName(),
                account.getEmail(),
                account.getRole().getCode().name(),
                account.getStatus().name(),
                account.getQuotaBytes(),
                account.getUsedBytes()
        );
    }
}

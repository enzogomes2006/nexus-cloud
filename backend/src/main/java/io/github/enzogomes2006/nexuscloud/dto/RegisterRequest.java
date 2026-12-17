package io.github.enzogomes2006.nexuscloud.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import io.github.enzogomes2006.nexuscloud.validation.CanonicalEmail;

public record RegisterRequest(
        @NotBlank(message = "displayName is required")
        @Size(max = 100, message = "displayName must have at most 100 characters")
        String displayName,

        @NotBlank(message = "email is required")
        @CanonicalEmail
        @Size(max = 254, message = "email must have at most 254 characters")
        String email,

        @NotNull(message = "password is required")
        @Size(min = 15, max = 128, message = "password must have between 15 and 128 characters")
        String password
) {
    @Override
    public String toString() {
        return "RegisterRequest[displayName=" + displayName
                + ", email=" + email
                + ", password=[REDACTED]]";
    }
}

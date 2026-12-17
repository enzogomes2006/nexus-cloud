package io.github.enzogomes2006.nexuscloud.dto;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class RegisterRequestTest {
    @Test
    void toStringRedactsPassword() {
        String password = "a password that must stay secret";
        RegisterRequest request = new RegisterRequest("Reader", "reader@example.invalid", password);

        assertThat(request.toString())
                .doesNotContain(password)
                .contains("password=[REDACTED]");
    }
}

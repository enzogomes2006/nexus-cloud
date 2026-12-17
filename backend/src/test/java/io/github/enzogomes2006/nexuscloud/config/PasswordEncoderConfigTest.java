package io.github.enzogomes2006.nexuscloud.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

class PasswordEncoderConfigTest {
    @Test
    void usesArgon2idWithAnIndividualSaltForEachHash() {
        PasswordEncoder encoder = new PasswordEncoderConfig().passwordEncoder();
        String password = "a long password with spaces";

        String firstHash = encoder.encode(password);
        String secondHash = encoder.encode(password);

        assertThat(firstHash).startsWith("$argon2id$");
        assertThat(secondHash).startsWith("$argon2id$");
        assertThat(firstHash).isNotEqualTo(secondHash);
        assertThat(encoder.matches(password, firstHash)).isTrue();
        assertThat(encoder.matches(password, secondHash)).isTrue();
    }
}

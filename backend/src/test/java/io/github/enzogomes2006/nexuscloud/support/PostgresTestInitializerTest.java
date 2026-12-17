package io.github.enzogomes2006.nexuscloud.support;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PostgresTestInitializerTest {
    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {
            "jdbc:postgresql://127.0.0.1:5432/nexus_cloud_dev",
            "jdbc:postgresql://database.example.invalid:5432/nexus_cloud_test",
            "jdbc:postgresql://127.0.0.1:5432/nexus_cloud_test?currentSchema=public"
    })
    void rejectsUnsafeDatabaseTargets(String url) {
        assertThatThrownBy(() -> PostgresTestInitializer.validateUrl(url))
                .isInstanceOf(IllegalStateException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "jdbc:postgresql://127.0.0.1:5433/nexus_cloud_test",
            "jdbc:postgresql://localhost:5432/nexus_cloud_test"
    })
    void acceptsDedicatedLocalTestDatabase(String url) {
        assertThatCode(() -> PostgresTestInitializer.validateUrl(url)).doesNotThrowAnyException();
    }
}

package io.github.enzogomes2006.nexuscloud.support;

import java.util.UUID;
import org.springframework.boot.test.util.TestPropertyValues;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;

public class PostgresTestInitializer implements ApplicationContextInitializer<ConfigurableApplicationContext> {
    private static final String SCHEMA = "nexus_test_" + UUID.randomUUID().toString().replace("-", "");

    @Override
    public void initialize(ConfigurableApplicationContext context) {
        String url = context.getEnvironment().getProperty("TEST_DB_URL");
        validateUrl(url);
        // A fresh schema per JVM prevents reuse of any existing test rows.
        TestPropertyValues.of(
                "spring.datasource.url=" + url + "?currentSchema=" + SCHEMA,
                "spring.flyway.default-schema=" + SCHEMA,
                "spring.flyway.schemas=" + SCHEMA
        ).applyTo(context);
    }

    public static void validateUrl(String url) {
        if (url == null || !url.matches(
                "jdbc:postgresql://(127[.]0[.]0[.]1|localhost):[0-9]{1,5}/nexus_cloud_test")) {
            throw new IllegalStateException(
                    "TEST_DB_URL must target localhost:<port>/nexus_cloud_test without parameters; see docs/database/setup.md");
        }
    }
}

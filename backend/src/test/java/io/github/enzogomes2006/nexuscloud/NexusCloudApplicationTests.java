package io.github.enzogomes2006.nexuscloud;

import io.github.enzogomes2006.nexuscloud.support.PostgresTestInitializer;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
@ActiveProfiles("test")
@ContextConfiguration(initializers = PostgresTestInitializer.class)
class NexusCloudApplicationTests {

	@Test
	void contextLoads() {
	}

}

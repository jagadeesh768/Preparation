package com.example.demo;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
		"spring.ai.openai.api-key=test-key",
		"spring.ai.vectorstore.pgvector.initialize-schema=false",
		"spring.data.mongodb.uri=mongodb://localhost:27017/instrument_guide_test",
		"spring.data.mongodb.database=instrument_guide_test",
		"app.catalog.seed-defaults=false"
})
class PreparationApplicationTests {

	@Test
	void contextLoads() {
	}

}

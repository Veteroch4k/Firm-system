package com.veteroch4k.toolwarehouse;

import com.veteroch4k.toolwarehouse.models.events.ToolReservedEvent;
import org.mockito.Mockito;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

import java.util.List;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@TestConfiguration
public class TestContainerCfg {

	@Bean
	@ServiceConnection
	PostgreSQLContainer postgreSQLContainer() {
		return new PostgreSQLContainer(DockerImageName.parse("postgres:15"))
				.withInitScript("init.sql");
	}

	@Bean
	@ServiceConnection
	KafkaContainer kafkaContainer() {
		return new KafkaContainer(DockerImageName.parse("apache/kafka:3.9.1"));
	}

	@Bean
	public JwtDecoder jwtDecoder() {
		JwtDecoder jwtDecoder = Mockito.mock(JwtDecoder.class);

		Jwt jwt = Jwt.withTokenValue("dummy-token")
				.header("alg", "none")
				.claim("sub", "test-user")
				.claim("realm_access", Map.of("roles", List.of("ADMIN")))
				.build();

		when(jwtDecoder.decode(anyString())).thenReturn(jwt);

		return jwtDecoder;
	}

	@Bean
	public TestToolReservedListener testToolReservedListener() {
		return new TestToolReservedListener();
	}

	public static class TestToolReservedListener {

		private final BlockingQueue<ToolReservedEvent> events = new LinkedBlockingQueue<>();

		@KafkaListener(topics = "toolwarehouse-events", groupId = "test-toolwarehouse-group")
		public void listen(ToolReservedEvent event) {
			events.add(event);
		}

		public ToolReservedEvent poll(long timeout, TimeUnit unit) throws InterruptedException {
			return events.poll(timeout, unit);
		}

		public void clear() {
			events.clear();
		}
	}

}

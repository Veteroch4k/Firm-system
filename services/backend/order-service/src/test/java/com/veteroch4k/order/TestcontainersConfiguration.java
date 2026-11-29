package com.veteroch4k.order;

import com.veteroch4k.order.model.event.OrderCreatedEvent;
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

@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

	@Bean
	@ServiceConnection
	KafkaContainer kafkaContainer() {
		return new KafkaContainer(DockerImageName.parse("apache/kafka-native:3.9.1"));
	}

	@Bean
	@ServiceConnection
	PostgreSQLContainer postgresContainer() {
		return new PostgreSQLContainer(DockerImageName.parse("postgres:15"))
				.withInitScript("init.sql");
	}

	@Bean
	public JwtDecoder jwtDecoder() {
		JwtDecoder jwtDecoder = Mockito.mock(JwtDecoder.class);

		Jwt jwt = Jwt.withTokenValue("dummy-token")
				.header("alg", "none")
				.claim("sub", "test-user")
				.claim("realm_access", Map.of("roles", List.of("USER")))
				.build();

		when(jwtDecoder.decode(anyString())).thenReturn(jwt);

		return jwtDecoder;
	}

	@Bean
	public TestOrderCreatedListener testOrderCreatedListener() {
		return new TestOrderCreatedListener();
	}

	public static class TestOrderCreatedListener {

		private final BlockingQueue<OrderCreatedEvent> events = new LinkedBlockingQueue<>();

		@KafkaListener(topics = "order-events", groupId = "test-order-created-group")
		public void listen(OrderCreatedEvent event) {
			events.add(event);
		}

		public OrderCreatedEvent poll(long timeout, TimeUnit unit) throws InterruptedException {
			return events.poll(timeout, unit);
		}

		public void clear() {
			events.clear();
		}
	}

}

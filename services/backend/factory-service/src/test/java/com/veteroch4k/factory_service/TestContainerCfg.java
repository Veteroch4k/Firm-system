package com.veteroch4k.factory_service;

import com.veteroch4k.factory_service.models.commands.MaterialReservationCommand;
import com.veteroch4k.factory_service.models.commands.SignOrderCommand;
import com.veteroch4k.factory_service.models.commands.ToolReservationCommand;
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
	public TestSagaListener testSagaListener() {
		return new TestSagaListener();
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

	public static class TestSagaListener {

		private final BlockingQueue<MaterialReservationCommand> materialCommands = new LinkedBlockingQueue<>();
		private final BlockingQueue<ToolReservationCommand> toolCommands = new LinkedBlockingQueue<>();
		private final BlockingQueue<SignOrderCommand> signOrderCommands = new LinkedBlockingQueue<>();

		@KafkaListener(topics = "warehouse-commands", groupId = "test-warehouse-group")
		public void listenMaterial(MaterialReservationCommand command) {
			materialCommands.add(command);
		}

		@KafkaListener(topics = "toolwarehouse-commands", groupId = "test-toolwarehouse-group")
		public void listenTool(ToolReservationCommand command) {
			toolCommands.add(command);
		}

		@KafkaListener(topics = "employer-events", groupId = "test-employer-group")
		public void listenSignOrder(SignOrderCommand command) {
			signOrderCommands.add(command);
		}

		public MaterialReservationCommand pollMaterialCommand(long timeoutSeconds) throws InterruptedException {
			return materialCommands.poll(timeoutSeconds, TimeUnit.SECONDS);
		}

		public ToolReservationCommand pollToolCommand(long timeoutSeconds) throws InterruptedException {
			return toolCommands.poll(timeoutSeconds, TimeUnit.SECONDS);
		}

		public SignOrderCommand pollSignOrderCommand(long timeoutSeconds) throws InterruptedException {
			return signOrderCommands.poll(timeoutSeconds, TimeUnit.SECONDS);
		}

		public void clear() {
			materialCommands.clear();
			toolCommands.clear();
			signOrderCommands.clear();
		}
	}

}

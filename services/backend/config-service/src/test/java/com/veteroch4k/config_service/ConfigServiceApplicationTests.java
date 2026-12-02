package com.veteroch4k.config_service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.cloud.config.server.environment.vault.SpringVaultEnvironmentRepository;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ConfigServiceApplicationTests {

	@MockitoBean
	private SpringVaultEnvironmentRepository repository;

	@Autowired
	private MockMvc mockMvc;

	@Test
	void shouldAllowHealthWithoutAuth() throws Exception {
		mockMvc.perform(get("/actuator/health"))
				.andExpect(status().isOk());
	}

	@Test
	void shouldRequireAuthForConfigEndpoint() throws Exception {
		mockMvc.perform(get("/factory-service/default"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void shouldRejectWrongCredentials() throws Exception {
		mockMvc.perform(get("/factory-service/default")
						.with(httpBasic("test-user", "wrong-password")))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void shouldAllowActuatorInfoWithBasicAuth() throws Exception {
		mockMvc.perform(get("/actuator/info")
						.with(httpBasic("test-user", "test-password")))
				.andExpect(status().isOk());
	}

}

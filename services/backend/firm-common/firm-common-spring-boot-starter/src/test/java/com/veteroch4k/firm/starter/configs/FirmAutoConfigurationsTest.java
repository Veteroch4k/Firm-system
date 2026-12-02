package com.veteroch4k.firm.starter.configs;

import com.veteroch4k.firm.starter.exceptions.GlobalExceptionHandler;
import com.veteroch4k.firm.starter.otlp.InstallOpenTelemetryAppender;
import io.opentelemetry.api.OpenTelemetry;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.boot.kafka.autoconfigure.KafkaAutoConfiguration;
import org.springframework.boot.opentelemetry.autoconfigure.OpenTelemetrySdkAutoConfiguration;
import org.springframework.kafka.core.KafkaOperations;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class FirmAutoConfigurationsTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner();
    private final WebApplicationContextRunner webContextRunner = new WebApplicationContextRunner();

    @Test
    void shouldRegisterGlobalExceptionHandlerInServletWebApp() {
        webContextRunner
                .withConfiguration(AutoConfigurations.of(FirmWebAutoConfiguration.class))
                .run(context -> assertThat(context).hasSingleBean(GlobalExceptionHandler.class));
    }

    @Test
    void shouldNotRegisterGlobalExceptionHandlerInNonWebApp() {
        contextRunner
                .withConfiguration(AutoConfigurations.of(FirmWebAutoConfiguration.class))
                .run(context -> assertThat(context).doesNotHaveBean(GlobalExceptionHandler.class));
    }

    @Test
    void shouldBackOffWhenCustomGlobalExceptionHandlerExists() {
        GlobalExceptionHandler custom = new GlobalExceptionHandler();
        webContextRunner
                .withConfiguration(AutoConfigurations.of(FirmWebAutoConfiguration.class))
                .withBean(GlobalExceptionHandler.class, () -> custom)
                .run(context -> assertThat(context.getBean(GlobalExceptionHandler.class)).isSameAs(custom));
    }

    @Test
    void shouldRegisterSecurityBeansAndExtractRealmRoles() {
        webContextRunner
                .withConfiguration(AutoConfigurations.of(FirmSecurityAutoConfiguration.class))
                .withBean(JwtDecoder.class, () -> mock(JwtDecoder.class))
                .run(context -> {
                    assertThat(context).hasSingleBean(SecurityFilterChain.class);
                    assertThat(context).hasSingleBean(JwtAuthenticationConverter.class);

                    JwtAuthenticationConverter converter = context.getBean(JwtAuthenticationConverter.class);
                    Jwt jwt = new Jwt(
                            "token",
                            Instant.now(),
                            Instant.now().plusSeconds(60),
                            Map.of("alg", "none"),
                            Map.of("sub", "user1", "realm_access", Map.of("roles", List.of("ADMIN", "USER")))
                    );

                    var auth = converter.convert(jwt);
                    assertThat(auth).isNotNull();
                    assertThat(auth.getAuthorities())
                            .extracting(GrantedAuthority::getAuthority)
                            .filteredOn(a -> a.startsWith("ROLE_"))
                            .containsExactlyInAnyOrder("ROLE_ADMIN", "ROLE_USER");
                });
    }

    @Test
    void shouldReturnEmptyAuthoritiesWhenRealmAccessMissingOrInvalid() {
        FirmSecurityAutoConfiguration config = new FirmSecurityAutoConfiguration();
        JwtAuthenticationConverter converter = config.jwtAuthenticationConverter();

        Jwt jwtWithoutClaim = new Jwt(
                "token",
                Instant.now(),
                Instant.now().plusSeconds(60),
                Map.of("alg", "none"),
                Map.of("sub", "user1")
        );
        Jwt jwtWithNonCollectionRoles = new Jwt(
                "token",
                Instant.now(),
                Instant.now().plusSeconds(60),
                Map.of("alg", "none"),
                Map.of("sub", "user1", "realm_access", Map.of("roles", "ADMIN"))
        );

        assertThat(converter.convert(jwtWithoutClaim).getAuthorities())
                .extracting(GrantedAuthority::getAuthority)
                .filteredOn(a -> a.startsWith("ROLE_"))
                .isEmpty();
        assertThat(converter.convert(jwtWithNonCollectionRoles).getAuthorities())
                .extracting(GrantedAuthority::getAuthority)
                .filteredOn(a -> a.startsWith("ROLE_"))
                .isEmpty();
    }

    @Test
    void shouldBackOffWhenCustomJwtAuthenticationConverterExists() {
        JwtAuthenticationConverter custom = new JwtAuthenticationConverter();
        webContextRunner
                .withConfiguration(AutoConfigurations.of(FirmSecurityAutoConfiguration.class))
                .withBean(JwtDecoder.class, () -> mock(JwtDecoder.class))
                .withBean(JwtAuthenticationConverter.class, () -> custom)
                .run(context -> {
                    assertThat(context).hasSingleBean(SecurityFilterChain.class);
                    assertThat(context.getBean(JwtAuthenticationConverter.class)).isSameAs(custom);
                });
    }

    @Test
    void shouldRegisterTracingAppenderOnlyWhenOpenTelemetryBeanExists() {
        contextRunner
                .withConfiguration(AutoConfigurations.of(FirmTracingAutoConfiguration.class))
                .run(context -> assertThat(context).doesNotHaveBean(InstallOpenTelemetryAppender.class));

        contextRunner
                .withConfiguration(AutoConfigurations.of(FirmTracingAutoConfiguration.class))
                .withBean(OpenTelemetry.class, OpenTelemetry::noop)
                .run(context -> assertThat(context).hasSingleBean(InstallOpenTelemetryAppender.class));
    }

    @Test
    void shouldRegisterTracingAppenderAfterOpenTelemetrySdkAutoConfiguration() {
        contextRunner
                .withConfiguration(AutoConfigurations.of(OpenTelemetrySdkAutoConfiguration.class, FirmTracingAutoConfiguration.class))
                .run(context -> {
                    assertThat(context).hasSingleBean(OpenTelemetry.class);
                    assertThat(context).hasSingleBean(InstallOpenTelemetryAppender.class);
                });
    }

    @Test
    void shouldRegisterKafkaErrorHandlerOnlyWhenKafkaOperationsBeanExists() {
        contextRunner
                .withConfiguration(AutoConfigurations.of(FirmKafkaAutoConfiguration.class))
                .run(context -> assertThat(context).doesNotHaveBean(CommonErrorHandler.class));

        contextRunner
                .withConfiguration(AutoConfigurations.of(FirmKafkaAutoConfiguration.class))
                .withBean(KafkaOperations.class, () -> mock(KafkaOperations.class))
                .run(context -> {
                    assertThat(context).hasSingleBean(CommonErrorHandler.class);
                    assertThat(context.getBean(CommonErrorHandler.class)).isInstanceOf(DefaultErrorHandler.class);
                });
    }

    @Test
    void shouldBackOffWhenCustomKafkaErrorHandlerExists() {
        CommonErrorHandler custom = mock(CommonErrorHandler.class);
        contextRunner
                .withConfiguration(AutoConfigurations.of(FirmKafkaAutoConfiguration.class))
                .withBean(KafkaOperations.class, () -> mock(KafkaOperations.class))
                .withBean(CommonErrorHandler.class, () -> custom)
                .run(context -> assertThat(context.getBean(CommonErrorHandler.class)).isSameAs(custom));
    }

    @Test
    void shouldRegisterKafkaErrorHandlerAfterKafkaAutoConfiguration() {
        contextRunner
                .withConfiguration(AutoConfigurations.of(KafkaAutoConfiguration.class, FirmKafkaAutoConfiguration.class))
                .run(context -> {
                    assertThat(context).hasSingleBean(KafkaOperations.class);
                    assertThat(context).hasSingleBean(CommonErrorHandler.class);
                    assertThat(context.getBean(CommonErrorHandler.class)).isInstanceOf(DefaultErrorHandler.class);
                });
    }
}

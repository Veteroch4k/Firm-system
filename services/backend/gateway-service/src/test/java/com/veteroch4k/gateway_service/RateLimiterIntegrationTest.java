package com.veteroch4k.gateway_service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.client.registration.ReactiveClientRegistrationRepository;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;
import static org.assertj.core.api.Assertions.assertThat;


@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import({TestContainerCfg.class})
public class RateLimiterIntegrationTest {

    private WebTestClient webClient;

    @MockitoBean
    private ReactiveClientRegistrationRepository clientRegistrationRepository;

    @MockitoBean
    private ReactiveJwtDecoder reactiveJwtDecoder;

    @LocalServerPort
    private int port;

    @BeforeEach
    void setUp() {
        webClient = WebTestClient.bindToServer()
                .baseUrl("http://localhost:" + port)
                .build();
    }

    @Test
    void shouldReturn429AndResistXffSpoofing() {
        // Прогрев Netty/Redis Lua-скрипта на отдельном IP, чтобы JIT-задержка не исказила burst
        webClient.get()
                .uri("/product/api/product/all")
                .header("X-Forwarded-For", "1.1.1.1, 203.0.113.1")
                .exchange()
                .expectStatus().isOk();

        AtomicInteger okCount = new AtomicInteger();
        AtomicInteger tooManyCount = new AtomicInteger();

        IntStream.range(0, 15).parallel().forEach(i -> {
            int status = webClient.get()
                    .uri("/product/api/product/all")
                    .header("X-Forwarded-For", "1.1.1.1, 203.0.113.10")
                    .exchange()
                    .returnResult(Void.class)
                    .getStatus()
                    .value();

            if (status == 200) okCount.incrementAndGet();
            else if (status == 429) tooManyCount.incrementAndGet();
        });

        assertThat(okCount.get()).as("должно пройти не больше burstCapacity (+1 на границе секунды)").isBetween(5, 6);
        assertThat(tooManyCount.get()).as("остальные запросы должны быть отсечены").isGreaterThanOrEqualTo(9);

        // Клиент пытается обойти лимит, подменяя левый IP в X-Forwarded-For:
        // последний доверенный хоп (203.0.113.10) остаётся тем же -> должен получить 429
        webClient.get()
                .uri("/product/api/product/all")
                .header("X-Forwarded-For", "9.9.9.9, 203.0.113.10")
                .exchange()
                .expectStatus().isEqualTo(429);

        // Другой реальный клиент за прокси (203.0.113.20) получает отдельный бакет -> 200
        webClient.get()
                .uri("/product/api/product/all")
                .header("X-Forwarded-For", "1.1.1.1, 203.0.113.20")
                .exchange()
                .expectStatus().isOk();
    }

}



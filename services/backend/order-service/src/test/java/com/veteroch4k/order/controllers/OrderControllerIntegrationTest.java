package com.veteroch4k.order.controllers;

import com.veteroch4k.order.BaseIntegrationTest;
import com.veteroch4k.order.TestcontainersConfiguration;
import com.veteroch4k.order.dto.orderDTO.OrderRequestDTO;
import com.veteroch4k.order.model.Order;
import com.veteroch4k.order.model.OrderStatus;
import com.veteroch4k.order.model.OutboxEvent;
import com.veteroch4k.order.model.OutboxStatus;
import com.veteroch4k.order.model.event.OrderCreatedEvent;
import com.veteroch4k.order.repository.OrderRepository;
import com.veteroch4k.order.repository.OutboxEventRepository;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;

public class OrderControllerIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OutboxEventRepository outboxEventRepository;

    @Autowired
    private TestcontainersConfiguration.TestOrderCreatedListener orderCreatedListener;

    @AfterEach
    void tearDown() {
        outboxEventRepository.deleteAll();
        orderRepository.deleteAll();
        orderCreatedListener.clear();
    }

    @Test
    void shouldCreateOrderViaHttp() throws InterruptedException {

        Long productId = 1L;
        Long productQuantity = 10L;

        OrderRequestDTO requestDTO = new OrderRequestDTO(productId, productQuantity);

        Integer createdOrderId = given()
                .header("Authorization", "Bearer dummy-token")
                .contentType(ContentType.JSON)
                .body(requestDTO)
        .when()
                .post("/api/order")
        .then()
                .statusCode(201)
                .body("orderId", notNullValue())
                .body("productId", equalTo(productId.intValue()))
                .body("productQuantity", equalTo(productQuantity.intValue()))
                .body("status", equalTo("PENDING"))
                .extract()
                .path("orderId");

        assertEquals(1, orderRepository.count());

        OrderCreatedEvent event = orderCreatedListener.poll(10, TimeUnit.SECONDS);
        assertThat(event).isNotNull();
        assertThat(event.orderId()).isEqualTo(createdOrderId.longValue());
        assertThat(event.productId()).isEqualTo(productId);
        assertThat(event.productQuantity()).isEqualTo(productQuantity);

        await()
                .atMost(Duration.ofSeconds(5))
                .pollInterval(Duration.ofMillis(100))
                .untilAsserted(() -> {
                    List<OutboxEvent> events = outboxEventRepository.findAll();
                    assertThat(events).hasSize(1);
                    assertThat(events.getFirst().getStatus()).isEqualTo(OutboxStatus.SENT);
                    assertThat(events.getFirst().getSentAt()).isNotNull();
                });
    }

    @Test
    void shouldGetOrderByDatesBetween() {

        Long productId = 5L;
        Long productQuantity = 10L;

        Order oldOrder = new Order(
                1L,
                productQuantity,
                LocalDate.now().minusDays(10),
                LocalDate.now(),
                OrderStatus.COMPLETED
        );

        Order validOrder = new Order(
                productId,
                productQuantity,
                LocalDate.now().minusDays(1),
                LocalDate.now(),
                OrderStatus.COMPLETED
        );

        Order validYounger = new Order(
                2L,
                productQuantity,
                LocalDate.now().plusDays(10),
                LocalDate.now().plusDays(11),
                OrderStatus.COMPLETED
        );


        String startDate = LocalDate.now().minusDays(5).toString();
        String endDate = LocalDate.now().plusDays(5).toString();

        orderRepository.save(oldOrder);
        orderRepository.save(validOrder);
        orderRepository.save(validYounger);


        given()
                .header("Authorization", "Bearer dummy-token")
                .contentType(ContentType.JSON)
                .queryParam("start", startDate)
                .queryParam("end", endDate)
        .when()
                .get("/api/order/between-dates")
        .then()
                .statusCode(200)
                .body("content.size()", equalTo(1))
                .body("content[0].productId", equalTo(productId.intValue()));
    }
}

package com.veteroch4k.order.services;

import com.veteroch4k.order.BaseIntegrationTest;
import com.veteroch4k.order.model.Order;
import com.veteroch4k.order.model.OrderStatus;
import com.veteroch4k.order.model.event.OrderReadyEvent;
import com.veteroch4k.order.repository.OrderRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.KafkaTemplate;

import java.time.Duration;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

public class KafkaConsumerServiceIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private KafkaTemplate<String, Object> kafkaTemplate;

    @AfterEach
    void tearDown() {
        orderRepository.deleteAll();
    }

    @Test
    void shouldMarkOrderAsCompleted() {
        Order saved = orderRepository.save(new Order(
                10L, 5L, LocalDate.now(), LocalDate.now().plusDays(10), OrderStatus.PENDING
        ));

        kafkaTemplate.send("order-ready-events", String.valueOf(saved.getId()), new OrderReadyEvent(saved.getId()));

        await()
                .atMost(Duration.ofSeconds(10))
                .pollInterval(Duration.ofMillis(200))
                .untilAsserted(() -> {
                    Order updated = orderRepository.findById(saved.getId()).orElseThrow();
                    assertThat(updated.getOrderStatus()).isEqualTo(OrderStatus.COMPLETED);
                });
    }

    @Test
    void shouldHandleDuplicateOrderReadyEvent() {
        Order saved = orderRepository.save(new Order(
                10L, 5L, LocalDate.now(), LocalDate.now().plusDays(10), OrderStatus.PENDING
        ));
        OrderReadyEvent event = new OrderReadyEvent(saved.getId());

        kafkaTemplate.send("order-ready-events", String.valueOf(saved.getId()), event);
        kafkaTemplate.send("order-ready-events", String.valueOf(saved.getId()), event);

        await()
                .atMost(Duration.ofSeconds(10))
                .pollInterval(Duration.ofMillis(200))
                .untilAsserted(() -> {
                    Order updated = orderRepository.findById(saved.getId()).orElseThrow();
                    assertThat(updated.getOrderStatus()).isEqualTo(OrderStatus.COMPLETED);
                });
    }
}

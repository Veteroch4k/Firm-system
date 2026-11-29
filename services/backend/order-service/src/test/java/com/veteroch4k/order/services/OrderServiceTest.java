package com.veteroch4k.order.services;

import com.veteroch4k.firm.starter.exceptions.ResourceNotFoundException;
import com.veteroch4k.order.model.Order;
import com.veteroch4k.order.model.OrderStatus;
import com.veteroch4k.order.repository.OrderRepository;
import com.veteroch4k.order.service.KafkaProducerService;
import com.veteroch4k.order.service.OrderService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private KafkaProducerService kafkaProducerService;

    @InjectMocks
    private OrderService orderService;

    @Test
    void shouldThrowExceptionWhenOrderIsEmpty() {
        Long orderId = 1L;
        when(orderRepository.findById(orderId)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> orderService.findOrderById(orderId));
    }

    @Test
    void shouldThrowExceptionWhenStartDateAfterEndDate() {
        LocalDate start = LocalDate.of(2026, 9, 10);
        LocalDate end = LocalDate.of(2026, 9, 1);

        assertThrows(
                IllegalArgumentException.class,
                () -> orderService.findByOrdersByDateBetween(start, end, PageRequest.of(0, 10))
        );
    }

    @Test
    void shouldCompletePendingOrder() {
        Long orderId = 1L;
        Order order = new Order(10L, 5L, LocalDate.now(), LocalDate.now().plusDays(10), OrderStatus.PENDING);
        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));

        orderService.completeOrder(orderId);

        assertThat(order.getOrderStatus()).isEqualTo(OrderStatus.COMPLETED);
    }

    @Test
    void shouldKeepAlreadyCompletedOrder() {
        Long orderId = 1L;
        Order order = new Order(10L, 5L, LocalDate.now(), LocalDate.now().plusDays(10), OrderStatus.COMPLETED);
        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));

        orderService.completeOrder(orderId);

        assertThat(order.getOrderStatus()).isEqualTo(OrderStatus.COMPLETED);
    }

    @Test
    void shouldThrowWhenCompletingMissingOrder() {
        Long orderId = 99L;
        when(orderRepository.findById(orderId)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> orderService.completeOrder(orderId));
    }
}

package com.veteroch4k.order.service;

import com.veteroch4k.order.model.event.OrderReadyEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class KafkaConsumerService {

    private final OrderService orderService;

    @KafkaListener(
            topics = "${app.kafka.topics.order-ready-events:order-ready-events}",
            groupId = "${app.kafka.groups.order-ready:order-ready-group}"
    )
    public void listenOnOrderEvents(OrderReadyEvent event) {

        log.info("Получено событие OrderReadyEvent: orderId={}", event.orderId());

        orderService.completeOrder(event.orderId());


    }
}

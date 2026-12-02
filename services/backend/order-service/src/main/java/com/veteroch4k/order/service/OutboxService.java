package com.veteroch4k.order.service;

import com.veteroch4k.order.model.OutboxEvent;
import com.veteroch4k.order.model.event.OrderCreatedEvent;
import com.veteroch4k.order.repository.OutboxEventRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

@Service
public class OutboxService {

    public static final String ORDER_CREATED_TYPE = "OrderCreatedEvent";
    private final OutboxEventRepository outboxEventRepository;
    private final ObjectMapper objectMapper;
    private final String orderEventsTopic;

    public OutboxService(
            OutboxEventRepository outboxEventRepository,
            ObjectMapper objectMapper,
            @Value("${app.kafka.topics.order-events:order-events}") String orderEventsTopic
    )
    {
        this.outboxEventRepository = outboxEventRepository;
        this.objectMapper = objectMapper;
        this.orderEventsTopic = orderEventsTopic;
    }

    public void saveOrderCreatedEvent(OrderCreatedEvent event) {
        String payload = objectMapper.writeValueAsString(event);
        OutboxEvent outboxEvent = new OutboxEvent(
                String.valueOf(event.orderId()),
                orderEventsTopic,
                ORDER_CREATED_TYPE,
                payload
        );
        outboxEventRepository.save(outboxEvent);
    }
}
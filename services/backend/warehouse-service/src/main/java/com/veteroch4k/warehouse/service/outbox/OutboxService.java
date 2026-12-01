package com.veteroch4k.warehouse.service.outbox;

import com.veteroch4k.warehouse.models.OutboxEvent;
import com.veteroch4k.warehouse.models.events.MaterialReservedEvent;
import com.veteroch4k.warehouse.repositories.OutboxEventRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

@Service
@Slf4j
public class OutboxService {

    public static final String EVENT_CREATED_TYPE = "MaterialReservedEvent";
    private final OutboxEventRepository outboxEventRepository;
    private final ObjectMapper objectMapper;
    private final String reservationEventTopic;

    public OutboxService(
            OutboxEventRepository outboxEventRepository,
            ObjectMapper objectMapper,
            @Value("${app.kafka.topics.warehouse-events:warehouse-events}") String reservationEventTopic
    ) {
        this.outboxEventRepository = outboxEventRepository;
        this.objectMapper = objectMapper;
        this.reservationEventTopic = reservationEventTopic;
    }

    public void createReservation(MaterialReservedEvent materialReservedEvent) {

        String payLoad = objectMapper.writeValueAsString(materialReservedEvent);

        OutboxEvent outboxEvent = new OutboxEvent(
                String.valueOf(materialReservedEvent.orderId()),
                reservationEventTopic,
                EVENT_CREATED_TYPE,
                payLoad
        );
        outboxEventRepository.save(outboxEvent);

        log.info("Created reservation outbox_event_id={}, order_id={}", outboxEvent.getId(), materialReservedEvent.orderId());
    }
}

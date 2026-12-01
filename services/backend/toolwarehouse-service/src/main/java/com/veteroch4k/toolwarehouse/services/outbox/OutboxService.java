package com.veteroch4k.toolwarehouse.services.outbox;

import com.veteroch4k.toolwarehouse.models.events.ToolReservedEvent;
import com.veteroch4k.toolwarehouse.models.outbox.OutboxEvent;
import com.veteroch4k.toolwarehouse.repositories.OutboxEventRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

@Service
@Slf4j
public class OutboxService {

    public static final String EVENT_CREATED_TYPE = "ToolReservedEvent";
    private final OutboxEventRepository outboxEventRepository;
    private final ObjectMapper objectMapper;
    private final String reservationEventTopic;

    public OutboxService(
            OutboxEventRepository outboxEventRepository,
            ObjectMapper objectMapper,
            @Value("${app.kafka.topics.toolwarehouse-events:toolwarehouse-events}") String reservationEventTopic
    ) {
        this.outboxEventRepository = outboxEventRepository;
        this.objectMapper = objectMapper;
        this.reservationEventTopic = reservationEventTopic;
    }



    public void createReservation(ToolReservedEvent toolReservedEvent) {

        String payLoad = objectMapper.writeValueAsString(toolReservedEvent);

        OutboxEvent outboxEvent = new OutboxEvent(
                String.valueOf(toolReservedEvent.orderId()),
                reservationEventTopic,
                EVENT_CREATED_TYPE,
                payLoad
        );
        outboxEventRepository.save(outboxEvent);

        log.info("Created reservation outbox_event_id={}, order_id={}", outboxEvent.getId(), toolReservedEvent.orderId());




    }
}

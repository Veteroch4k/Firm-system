package com.veteroch4k.factory_service.services.outbox;

import com.veteroch4k.factory_service.models.commands.MaterialReservationCommand;
import com.veteroch4k.factory_service.models.commands.SignOrderCommand;
import com.veteroch4k.factory_service.models.commands.ToolReservationCommand;
import com.veteroch4k.factory_service.models.outbox.OutboxEvent;
import com.veteroch4k.factory_service.repository.OutboxEventRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

@Service
@Slf4j
public class OutboxService {

    public static final String MATERIAL_RESERVATION = "MaterialReservationCommand";
    public static final String TOOL_RESERVATION = "ToolReservationCommand";
    public static final String SIGN_ORDER = "SignOrderCommand";

    private final OutboxEventRepository outboxEventRepository;
    private final ObjectMapper objectMapper;
    private final String warehouseCommandsTopic;
    private final String toolWarehouseCommandsTopic;
    private final String employerEventsTopic;

    public OutboxService(
            OutboxEventRepository outboxEventRepository,
            ObjectMapper objectMapper,
            @Value("${app.kafka.topics.warehouse-commands:warehouse-commands}") String warehouseCommandsTopic,
            @Value("${app.kafka.topics.toolwarehouse-commands:toolwarehouse-commands}") String toolWarehouseCommandsTopic,
            @Value("${app.kafka.topics.employer-events:employer-events}") String employerEventsTopic
    ) {
        this.outboxEventRepository = outboxEventRepository;
        this.objectMapper = objectMapper;
        this.warehouseCommandsTopic = warehouseCommandsTopic;
        this.toolWarehouseCommandsTopic = toolWarehouseCommandsTopic;
        this.employerEventsTopic = employerEventsTopic;
    }

    public void saveMaterialReservation(MaterialReservationCommand command) {
        save(command.orderId(), warehouseCommandsTopic, MATERIAL_RESERVATION, command);
    }

    public void saveToolReservation(ToolReservationCommand command) {
        save(command.orderId(), toolWarehouseCommandsTopic, TOOL_RESERVATION, command);
    }

    public void saveSignOrder(SignOrderCommand command) {
        save(command.orderId(), employerEventsTopic, SIGN_ORDER, command);
    }

    private void save(Long orderId, String topic, String eventType, Object payload) {
        OutboxEvent event = new OutboxEvent(
                String.valueOf(orderId),
                topic,
                eventType,
                objectMapper.writeValueAsString(payload)
        );
        outboxEventRepository.save(event);
        log.info("Создано outbox-событие id={}, type={}, orderId={}", event.getId(), eventType, orderId);
    }
}
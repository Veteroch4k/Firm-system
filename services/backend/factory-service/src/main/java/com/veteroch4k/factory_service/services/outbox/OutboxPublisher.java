package com.veteroch4k.factory_service.services.outbox;

import com.veteroch4k.factory_service.models.commands.MaterialReservationCommand;
import com.veteroch4k.factory_service.models.commands.SignOrderCommand;
import com.veteroch4k.factory_service.models.commands.ToolReservationCommand;
import com.veteroch4k.factory_service.models.outbox.OutboxEvent;
import com.veteroch4k.factory_service.repository.OutboxEventRepository;
import com.veteroch4k.factory_service.services.kafka.KafkaProducerService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.util.List;


@Service
@Slf4j
@RequiredArgsConstructor
public class OutboxPublisher {

    private static final int BATCH_SIZE = 50;
    private static final int MAX_RETRIES = 5;


    private final OutboxEventRepository outboxEventRepository;
    private final KafkaProducerService kafkaProducerService;
    private final ObjectMapper objectMapper;


    @Scheduled(fixedDelayString = "${app.outbox.poll-delay-ms:1000}")
    @Transactional
    public void publishPendingEvents() {
        List<OutboxEvent> batch = outboxEventRepository.findBatchForPublish(BATCH_SIZE);

        if (batch.isEmpty()) {
            return;
        }

        for (OutboxEvent event : batch) {
            try {
                Object payload = deserialize(event);
                kafkaProducerService.send(event.getTopic(), event.getAggregateId(), payload);
                event.markSent();
            } catch (Exception e) {
                log.error("Не удалось отправить outbox event id={}, retryCount={}",
                        event.getId(), event.getRetryCount() + 1, e);
                event.recordFailure(MAX_RETRIES);
                // Если Kafka недоступна, выходим из цикла, чтобы не ждать 50 * 10s
                break;
            }
        }

    }

    private Object deserialize(OutboxEvent event) {
        return switch (event.getEventType()) {
            case OutboxService.MATERIAL_RESERVATION ->
                    objectMapper.readValue(event.getPayload(), MaterialReservationCommand.class);
            case OutboxService.TOOL_RESERVATION ->
                    objectMapper.readValue(event.getPayload(), ToolReservationCommand.class);
            case OutboxService.SIGN_ORDER -> objectMapper.readValue(event.getPayload(), SignOrderCommand.class);
            default -> throw new IllegalArgumentException("Неизвестный тип outbox-события: " + event.getEventType());
        };
    }

}

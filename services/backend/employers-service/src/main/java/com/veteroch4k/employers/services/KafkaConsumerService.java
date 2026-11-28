package com.veteroch4k.employers.services;

import com.veteroch4k.employers.models.events.OrderReadyEvent;
import com.veteroch4k.employers.models.commands.SignOrderCommand;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Slf4j
@Service
public class KafkaConsumerService {

    private final EmployerSignService employerSignService;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    private final String orderReadyTopic;

    public KafkaConsumerService(
            EmployerSignService employerSignService,
            KafkaTemplate<String, Object> kafkaTemplate,
            @Value("${app.kafka.topics.order-ready-events:order-ready-events}") String orderReadyTopic)
    {
        this.employerSignService = employerSignService;
        this.kafkaTemplate = kafkaTemplate;
        this.orderReadyTopic = orderReadyTopic;
    }

    @KafkaListener(
            topics = "${app.kafka.topics.employer-events:employer-events}",
            groupId = "${app.kafka.groups.employer:employer-group}"
    )
    public void listenOnOrderEvents(SignOrderCommand command) {
        Long orderId = command.orderId();
        log.info("Принят заказ на подпись: orderId={}", orderId);

        try {
            employerSignService.processSign(command);
        } catch (DataIntegrityViolationException e) {
            log.warn("Дубликат подписи при конкурентной обработке: orderId={}", orderId);
        }

        String key = String.valueOf(orderId);

        try {
            kafkaTemplate.send(orderReadyTopic, key, new OrderReadyEvent(orderId))
                    .get(10, TimeUnit.SECONDS);
            log.info("Событие OrderReadyEvent отправлено: orderId={}", orderId);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Прервана отправка OrderReadyEvent для orderId=" + orderId, e);
        } catch (ExecutionException | TimeoutException e) {
            throw new IllegalStateException("Ошибка отправки OrderReadyEvent для orderId=" + orderId, e);
        }

    }
}

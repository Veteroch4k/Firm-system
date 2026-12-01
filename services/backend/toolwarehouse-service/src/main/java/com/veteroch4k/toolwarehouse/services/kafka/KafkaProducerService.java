package com.veteroch4k.toolwarehouse.services.kafka;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Service
@Slf4j
@RequiredArgsConstructor
public class KafkaProducerService {

    private final KafkaTemplate<String, Object> kafkaTemplate;


    public void send(String topic, String key, Object payload) {

        try {
            kafkaTemplate.send(topic, key, payload).get(10, TimeUnit.SECONDS);
            log.info("Сообщение отправлено в topic={}, key={}", topic, key);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Прервана отправка в topic=" + topic + ", key=" + key, e);
        } catch (ExecutionException | TimeoutException e) {
            throw new IllegalStateException("Ошибка отправки в topic=" + topic + ", key=" + key, e);
        }

    }


}

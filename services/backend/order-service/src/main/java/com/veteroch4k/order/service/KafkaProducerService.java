package com.veteroch4k.order.service;

import com.veteroch4k.order.model.event.OrderCreatedEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Service
@Slf4j
public class KafkaProducerService {

  private final KafkaTemplate<String, Object> kafkaTemplate;
  private final String orderTopicName;

  public KafkaProducerService(
          KafkaTemplate<String, Object> kafkaTemplate,
          @Value("${app.kafka.topics.order-events:order-events}") String orderTopicName)
  {
    this.kafkaTemplate = kafkaTemplate;
    this.orderTopicName = orderTopicName;
  }

  public void sendOrderCreatedEvent(OrderCreatedEvent event) {
    try {
      kafkaTemplate.send(orderTopicName, String.valueOf(event.orderId()), event)
              .get(10, TimeUnit.SECONDS);
      log.info("Событие OrderCreatedEvent отправлено: orderId={}", event.orderId());
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException("Прервана отправка OrderCreatedEvent для orderId=" + event.orderId(), e);
    } catch (ExecutionException | TimeoutException e) {
      throw new IllegalStateException("Ошибка отправки OrderCreatedEvent для orderId=" + event.orderId(), e);
    }
  }

}

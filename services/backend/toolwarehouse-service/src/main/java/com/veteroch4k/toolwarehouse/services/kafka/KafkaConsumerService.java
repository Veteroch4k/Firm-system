package com.veteroch4k.toolwarehouse.services.kafka;

import com.veteroch4k.toolwarehouse.models.commands.ToolReservationCommand;
import com.veteroch4k.toolwarehouse.services.ReservationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class KafkaConsumerService {

  private final ReservationService reservationService;

  @KafkaListener(
          topics = "${app.kafka.topics.toolwarehouse-commands:toolwarehouse-commands}",
          groupId = "${app.kafka.groups.toolwarehouse-group:toolwarehouse-group}")
  public void handleToolsRequest(ToolReservationCommand command) {
    log.info("Получено сообщение kafka: orderId={}", command.orderId());

    try {
      reservationService.processReservation(command);
    } catch (DataIntegrityViolationException e) {
      log.warn("Дубликат команды резервации инструментов при конкурентной обработке: orderId={}", command.orderId());
    }
  }

}


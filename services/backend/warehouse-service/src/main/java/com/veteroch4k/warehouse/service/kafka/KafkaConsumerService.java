package com.veteroch4k.warehouse.service.kafka;

import com.veteroch4k.warehouse.models.commands.MaterialReservationCommand;
import com.veteroch4k.warehouse.service.ReservationService;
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
          topics = "${app.kafka.topics.warehouse-commands:warehouse-commands}",
          groupId = "${app.kafka.groups.warehouse-group:warehouse-group}")
  public void handleMaterialRequest(MaterialReservationCommand command) {
    log.info("Получено сообщение kafka: orderId={}", command.orderId());

    try {
      reservationService.processReservation(command);
    } catch (DataIntegrityViolationException e) {
      log.warn("Дубликат команды резервации при конкурентной обработке: orderId={}", command.orderId());
    }
  }

}


package com.veteroch4k.factory_service.services.kafka;

import com.veteroch4k.factory_service.models.*;
import com.veteroch4k.factory_service.models.events.MaterialReservedEvent;
import com.veteroch4k.factory_service.models.events.OrderCreatedEvent;
import com.veteroch4k.factory_service.models.events.ToolReservedEvent;
import com.veteroch4k.factory_service.services.OrderReceivingService;
import com.veteroch4k.factory_service.services.ProductServiceClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class KafkaConsumerService {

    private final ProductServiceClient productServiceClient;
    private final OrderReceivingService orderReceivingService;

    @KafkaListener(
            topics = "${app.kafka.topics.order-events:order-events}",
            groupId = "${app.kafka.groups.factory-group:factory-group}"
    )
    public void listenOrderEvents(OrderCreatedEvent event) {

        log.info("Получено сообщение kafka: Заказ ID={}", event.orderId());
        if (orderReceivingService.isOrderAlreadyCreated(event.orderId())) {
            log.warn("Заказ {} уже существует, пропускаем вызов product-service", event.orderId());
            return;
        }
        // HTTP-вызов строго ВНЕ @Transactional
        ProductManufacturingInfo product = productServiceClient.getManufacturingInfo(event.productId());
        log.info("Получен заказ на производство продукта: {}", product.description());
        try {
            orderReceivingService.processOrder(product, event);
        } catch (DataIntegrityViolationException e) {
            log.warn("Дубликат заказа при конкурентной обработке: orderId={}", event.orderId());
        }
    }


    @KafkaListener(
            topics = "${app.kafka.topics.warehouse-events:warehouse-events}",
            groupId = "${app.kafka.groups.factory-group:factory-group}"
    )
    public void handleWarehouseResponse(MaterialReservedEvent event) {
        log.info("Получено сообщение kafka: укомплектованы материалы для заказа {}", event.orderId());
        orderReceivingService.handleMaterialsReserved(event.orderId());
    }


    @KafkaListener(
            topics = "${app.kafka.topics.toolwarehouse-events:toolwarehouse-events}",
            groupId = "${app.kafka.groups.factory-group:factory-group}"
    )
    public void handleToolResponse(ToolReservedEvent event) {
        log.info("Получено сообщение kafka: укомплектованы инструменты для заказа {}", event.orderId());
        orderReceivingService.handleToolsReserved(event.orderId());
    }
}
package com.veteroch4k.factory_service.services;

import com.veteroch4k.factory_service.models.*;
import com.veteroch4k.factory_service.models.commands.MaterialReservationCommand;
import com.veteroch4k.factory_service.models.commands.SignOrderCommand;
import com.veteroch4k.factory_service.models.commands.ToolReservationCommand;
import com.veteroch4k.factory_service.models.events.OrderCreatedEvent;
import com.veteroch4k.factory_service.models.factories.FactoryOrder;
import com.veteroch4k.factory_service.models.operations.RequiredMaterial;
import com.veteroch4k.factory_service.models.operations.RequiredTools;
import com.veteroch4k.factory_service.repository.factories.FactoryOrderRepository;
import com.veteroch4k.factory_service.repository.operations.OpMaterialsRepository;
import com.veteroch4k.factory_service.repository.operations.OperationToolsRepository;
import com.veteroch4k.factory_service.services.outbox.OutboxService;
import com.veteroch4k.firm.starter.exceptions.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
public class OrderReceivingService {

    private final OpMaterialsRepository opMaterialsRepository;
    private final OperationToolsRepository opToolsRepository;
    private final FactoryOrderRepository factoryOrderRepository;
    private final OutboxService outboxService;


    @Transactional(readOnly = true)
    public boolean isOrderAlreadyCreated(Long orderId) {
        return factoryOrderRepository.existsById(orderId);
    }


    @Transactional
    public void processOrder(ProductManufacturingInfo product, OrderCreatedEvent event) {
        if (factoryOrderRepository.existsById(event.orderId())) {
            log.warn("Заказ {} уже принят в обработку, пропускаем дубликат", event.orderId());
            return;
        }

        List<RequiredMaterial> requiredMaterials = opMaterialsRepository
                .getOperationMaterialsByOperationId(product.operationId())
                .stream()
                .map(opMat -> new RequiredMaterial(opMat.getMaterialId(), opMat.getQuantity()))
                .toList();
        List<RequiredTools> requiredTools = opToolsRepository
                .findAllByIdOperationId(product.operationId())
                .stream()
                .map(opTool -> new RequiredTools(opTool.getId().getToolTypeId(), opTool.getQuantity()))
                .toList();
        FactoryOrder order = new FactoryOrder(
                event.orderId(),
                event.productId(),
                event.productQuantity()
        );
        factoryOrderRepository.save(order);
        outboxService.saveMaterialReservation(
                new MaterialReservationCommand(event.orderId(), requiredMaterials, product.factoryId())
        );
        outboxService.saveToolReservation(
                new ToolReservationCommand(event.orderId(), requiredTools, product.factoryId())
        );
    }


    @Transactional
    public void handleMaterialsReserved(Long orderId) {
        FactoryOrder order = factoryOrderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Заказ не найден: " + orderId));
        if (order.markMaterialsReserved()) {
            log.info("Заказ {} укомплектован и готов к производству", orderId);
            outboxService.saveSignOrder(new SignOrderCommand(orderId));
        }
    }


    @Transactional
    public void handleToolsReserved(Long orderId) {
        FactoryOrder order = factoryOrderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Заказ не найден: " + orderId));
        if (order.markToolsReserved()) {
            log.info("Заказ {} укомплектован и готов к производству", orderId);
            outboxService.saveSignOrder(new SignOrderCommand(orderId));
        }
    }
}

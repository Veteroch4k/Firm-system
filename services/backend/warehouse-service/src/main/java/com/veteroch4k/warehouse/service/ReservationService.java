package com.veteroch4k.warehouse.service;

import com.veteroch4k.warehouse.models.FactoryMaterials;
import com.veteroch4k.warehouse.models.ProcessedOrder;
import com.veteroch4k.warehouse.models.commands.MaterialReservationCommand;
import com.veteroch4k.warehouse.models.commands.RequiredMaterial;
import com.veteroch4k.warehouse.models.events.MaterialReservedEvent;
import com.veteroch4k.warehouse.repositories.ProcessedOrderRepository;
import com.veteroch4k.warehouse.service.outbox.OutboxService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReservationService {

    private final ProcessedOrderRepository processedOrderRepository;
    private final FactoryMaterialService factoryMaterialService;
    private final MaterialAccountingService accountingService;
    private final OutboxService outboxService;

    @Transactional
    public void processReservation(MaterialReservationCommand command) {

        log.info("Начало резервации материалов для заказа ID: {}", command.orderId());

        if (processedOrderRepository.existsById(command.orderId())) {
            log.info("Заказ orderId={} уже обработан ранее, пропускаем дубль", command.orderId());
            return;
        }
        processedOrderRepository.save(new ProcessedOrder(command.orderId()));

        List<FactoryMaterials> materials = factoryMaterialService.getFactoryMaterials(command.factoryId());

        Map<Long, FactoryMaterials> balancesByMaterialId = new HashMap<>();
        for (FactoryMaterials material : materials) {
            balancesByMaterialId.put(material.getMaterial().getId(), material);
        }

        for (RequiredMaterial requiredMaterial : command.materials()) {
            FactoryMaterials balance = balancesByMaterialId.computeIfAbsent(
                    requiredMaterial.materialId(),
                    materialId -> factoryMaterialService.createEmptyBalance(command.factoryId(), materialId)
            );

            long currentAmount = balance.getQuantity();
            if (currentAmount < requiredMaterial.quantity()) {
                long deficit = requiredMaterial.quantity() - currentAmount;
                accountingService.supplyMaterial(requiredMaterial.materialId(), deficit, command.factoryId());
                balance.supply(deficit);
            }

            accountingService.spendMaterialForOrder(requiredMaterial.materialId(), requiredMaterial.quantity(), command.factoryId());
            balance.spend(requiredMaterial.quantity());
        }

        outboxService.createReservation(new MaterialReservedEvent(command.orderId()));

        log.info("Резервации материалов для заказа ID: {} прошла успешно", command.orderId());

    }

}

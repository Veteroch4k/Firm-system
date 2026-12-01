package com.veteroch4k.toolwarehouse.services;

import com.veteroch4k.toolwarehouse.models.FactoryTools;
import com.veteroch4k.toolwarehouse.models.ProcessedOrder;
import com.veteroch4k.toolwarehouse.models.commands.RequiredTools;
import com.veteroch4k.toolwarehouse.models.commands.ToolReservationCommand;
import com.veteroch4k.toolwarehouse.models.events.ToolReservedEvent;
import com.veteroch4k.toolwarehouse.repositories.ProcessedOrderRepository;
import com.veteroch4k.toolwarehouse.services.outbox.OutboxService;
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
    private final FactoryToolsService factoryToolsService;
    private final ToolAccountingService toolAccountingService;
    private final OutboxService outboxService;

    @Transactional
    public void processReservation(ToolReservationCommand command) {

        log.info("Начало резервации инструментов для заказа ID: {}", command.orderId());

        if (processedOrderRepository.existsById(command.orderId())) {
            log.info("Заказ orderId={} уже обработан ранее, пропускаем дубль", command.orderId());
            return;
        }
        processedOrderRepository.save(new ProcessedOrder(command.orderId()));

        List<FactoryTools> tools = factoryToolsService.getFactoryTools(command.factoryId());

        Map<Long, FactoryTools> currentBalances = new HashMap<>();

        for (FactoryTools tool : tools) {
            currentBalances.put(tool.getToolType().getId(), tool);
        }

        for (RequiredTools requiredTool : command.tools()) {

            FactoryTools balance = currentBalances.computeIfAbsent(
                    requiredTool.toolType(),
                    toolType -> factoryToolsService.createEmptyBalance(command.factoryId(), toolType)
            );

            long currentAmount = balance.getQuantity();

            if (currentAmount < requiredTool.quantity()) {
                long deficit = requiredTool.quantity() - currentAmount;
                toolAccountingService.supplyTool(requiredTool.toolType(), deficit, command.factoryId());
                balance.supply(deficit);
            }

            toolAccountingService.spendToolsForOrder(requiredTool.toolType(), requiredTool.quantity(), command.factoryId());
            balance.spend(requiredTool.quantity());
        }

        outboxService.createReservation(new ToolReservedEvent(command.orderId()));

        log.info("Резервация инструментов для заказа ID: {} прошла успешно", command.orderId());
    }
}

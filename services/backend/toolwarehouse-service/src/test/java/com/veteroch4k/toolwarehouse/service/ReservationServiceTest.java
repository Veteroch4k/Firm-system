package com.veteroch4k.toolwarehouse.service;

import com.veteroch4k.toolwarehouse.models.FactoryTools;
import com.veteroch4k.toolwarehouse.models.ProcessedOrder;
import com.veteroch4k.toolwarehouse.models.ToolType;
import com.veteroch4k.toolwarehouse.models.commands.RequiredTools;
import com.veteroch4k.toolwarehouse.models.commands.ToolReservationCommand;
import com.veteroch4k.toolwarehouse.models.events.ToolReservedEvent;
import com.veteroch4k.toolwarehouse.repositories.ProcessedOrderRepository;
import com.veteroch4k.toolwarehouse.services.FactoryToolsService;
import com.veteroch4k.toolwarehouse.services.ReservationService;
import com.veteroch4k.toolwarehouse.services.ToolAccountingService;
import com.veteroch4k.toolwarehouse.services.outbox.OutboxService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ReservationServiceTest {

    @Mock
    private ProcessedOrderRepository processedOrderRepository;

    @Mock
    private FactoryToolsService factoryToolsService;

    @Mock
    private ToolAccountingService toolAccountingService;

    @Mock
    private OutboxService outboxService;

    @InjectMocks
    private ReservationService reservationService;

    @Captor
    private ArgumentCaptor<Long> factoryToolsCaptor;

    @Test
    void shouldProcessReservationWhenEnoughTool() {
        Long toolTypeId1 = 2L;
        Long quantity1 = 6L;
        Long toolTypeId2 = 3L;
        Long quantity2 = 4L;

        Long orderId = 1L;
        Long factoryId = 5L;
        ToolReservationCommand command = new ToolReservationCommand(
                orderId,
                List.of(new RequiredTools(toolTypeId1, quantity1), new RequiredTools(toolTypeId2, quantity2)),
                factoryId
        );

        FactoryTools factoryTools1 = new FactoryTools(factoryId, toolTypeWithId(toolTypeId1, "Молоток"), 10L);
        FactoryTools factoryTools2 = new FactoryTools(factoryId, toolTypeWithId(toolTypeId2, "Дрель"), 6L);

        when(processedOrderRepository.existsById(orderId)).thenReturn(false);
        when(factoryToolsService.getFactoryTools(factoryId)).thenReturn(List.of(factoryTools1, factoryTools2));

        reservationService.processReservation(command);

        verify(processedOrderRepository).save(any(ProcessedOrder.class));
        verify(toolAccountingService, never()).supplyTool(any(), any(), any());
        verify(toolAccountingService, times(2)).spendToolsForOrder(
                factoryToolsCaptor.capture(), factoryToolsCaptor.capture(), factoryToolsCaptor.capture()
        );
        verify(outboxService).createReservation(new ToolReservedEvent(orderId));

        List<Long> values = factoryToolsCaptor.getAllValues();
        assertEquals(toolTypeId1, values.get(0));
        assertEquals(quantity1, values.get(1));
        assertEquals(factoryId, values.get(2));
        assertEquals(toolTypeId2, values.get(3));
        assertEquals(quantity2, values.get(4));
        assertEquals(factoryId, values.get(5));

        assertEquals(4L, factoryTools1.getQuantity());
        assertEquals(2L, factoryTools2.getQuantity());
    }

    @Test
    void shouldProcessReservationWhenNotEnoughTool() {
        Long toolTypeId1 = 2L;
        Long quantity1 = 10L;
        Long toolTypeId2 = 3L;
        Long quantity2 = 5L;

        Long orderId = 1L;
        Long factoryId = 5L;
        ToolReservationCommand command = new ToolReservationCommand(
                orderId,
                List.of(new RequiredTools(toolTypeId1, quantity1), new RequiredTools(toolTypeId2, quantity2)),
                factoryId
        );

        FactoryTools factoryTools1 = new FactoryTools(factoryId, toolTypeWithId(toolTypeId1, "Молоток"), 6L);
        FactoryTools factoryTools2 = new FactoryTools(factoryId, toolTypeWithId(toolTypeId2, "Дрель"), 4L);

        when(processedOrderRepository.existsById(orderId)).thenReturn(false);
        when(factoryToolsService.getFactoryTools(factoryId)).thenReturn(List.of(factoryTools1, factoryTools2));

        reservationService.processReservation(command);

        verify(processedOrderRepository).save(any(ProcessedOrder.class));
        verify(toolAccountingService, times(2)).supplyTool(
                factoryToolsCaptor.capture(), factoryToolsCaptor.capture(), factoryToolsCaptor.capture()
        );
        verify(toolAccountingService, times(2)).spendToolsForOrder(
                factoryToolsCaptor.capture(), factoryToolsCaptor.capture(), factoryToolsCaptor.capture()
        );
        verify(outboxService).createReservation(new ToolReservedEvent(orderId));

        List<Long> values = factoryToolsCaptor.getAllValues();
        assertEquals(toolTypeId1, values.get(0));
        assertEquals(4L, values.get(1));
        assertEquals(factoryId, values.get(2));
        assertEquals(toolTypeId2, values.get(3));
        assertEquals(1L, values.get(4));
        assertEquals(factoryId, values.get(5));

        assertEquals(toolTypeId1, values.get(6));
        assertEquals(quantity1, values.get(7));
        assertEquals(factoryId, values.get(8));
        assertEquals(toolTypeId2, values.get(9));
        assertEquals(quantity2, values.get(10));
        assertEquals(factoryId, values.get(11));

        assertEquals(0L, factoryTools1.getQuantity());
        assertEquals(0L, factoryTools2.getQuantity());
    }

    @Test
    void shouldSkipWhenOrderAlreadyProcessed() {
        Long orderId = 7L;
        ToolReservationCommand command = new ToolReservationCommand(
                orderId, List.of(new RequiredTools(2L, 5L)), 5L
        );

        when(processedOrderRepository.existsById(orderId)).thenReturn(true);

        reservationService.processReservation(command);

        verify(processedOrderRepository, never()).save(any());
        verifyNoInteractions(factoryToolsService, toolAccountingService, outboxService);
    }

    private ToolType toolTypeWithId(Long id, String name) {
        ToolType toolType = new ToolType(name, null);
        ReflectionTestUtils.setField(toolType, "id", id);
        return toolType;
    }
}

package com.veteroch4k.warehouse.service;

import com.veteroch4k.warehouse.models.FactoryMaterials;
import com.veteroch4k.warehouse.models.Material;
import com.veteroch4k.warehouse.models.ProcessedOrder;
import com.veteroch4k.warehouse.models.commands.MaterialReservationCommand;
import com.veteroch4k.warehouse.models.commands.RequiredMaterial;
import com.veteroch4k.warehouse.models.events.MaterialReservedEvent;
import com.veteroch4k.warehouse.repositories.ProcessedOrderRepository;
import com.veteroch4k.warehouse.service.outbox.OutboxService;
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

    @InjectMocks
    private ReservationService reservationService;

    @Mock
    private ProcessedOrderRepository processedOrderRepository;

    @Mock
    private FactoryMaterialService factoryMaterialService;

    @Mock
    private MaterialAccountingService accountingService;

    @Mock
    private OutboxService outboxService;

    @Captor
    private ArgumentCaptor<Long> materialCaptor;

    @Test
    void shouldProcessReservationWhenHavingEnoughMaterials() {
        Long materialId1 = 1L;
        Long quantity1 = 3L;
        RequiredMaterial material1 = new RequiredMaterial(materialId1, quantity1);

        Long materialId2 = 2L;
        Long quantity2 = 6L;
        RequiredMaterial material2 = new RequiredMaterial(materialId2, quantity2);

        Long orderId = 1L;
        Long factoryId = 2L;
        MaterialReservationCommand command = new MaterialReservationCommand(
                orderId, List.of(material1, material2), factoryId
        );

        Material fMaterial1 = materialWithId(materialId1, "Сталь");
        FactoryMaterials factoryMaterials1 = new FactoryMaterials(factoryId, fMaterial1, 5L);

        Material fMaterial2 = materialWithId(materialId2, "Кожа");
        FactoryMaterials factoryMaterials2 = new FactoryMaterials(factoryId, fMaterial2, 10L);

        when(processedOrderRepository.existsById(orderId)).thenReturn(false);
        when(factoryMaterialService.getFactoryMaterials(factoryId))
                .thenReturn(List.of(factoryMaterials1, factoryMaterials2));

        reservationService.processReservation(command);

        verify(processedOrderRepository).save(any(ProcessedOrder.class));
        verify(accountingService, never()).supplyMaterial(any(), any(), any());
        verify(accountingService, times(2)).spendMaterialForOrder(materialCaptor.capture(), materialCaptor.capture(), any());
        verify(outboxService).createReservation(new MaterialReservedEvent(orderId));

        List<Long> capturedArguments = materialCaptor.getAllValues();
        assertEquals(materialId1, capturedArguments.get(0));
        assertEquals(quantity1, capturedArguments.get(1));
        assertEquals(materialId2, capturedArguments.get(2));
        assertEquals(quantity2, capturedArguments.get(3));

        assertEquals(2L, factoryMaterials1.getQuantity());
        assertEquals(4L, factoryMaterials2.getQuantity());
    }

    @Test
    void shouldProcessReservationWhenHavingNotEnoughMaterials() {
        Long materialId1 = 1L;
        Long quantity1 = 5L;
        RequiredMaterial material1 = new RequiredMaterial(materialId1, quantity1);

        Long materialId2 = 2L;
        Long quantity2 = 10L;
        RequiredMaterial material2 = new RequiredMaterial(materialId2, quantity2);

        Long orderId = 1L;
        Long factoryId = 2L;
        MaterialReservationCommand command = new MaterialReservationCommand(
                orderId, List.of(material1, material2), factoryId
        );

        Material fMaterial1 = materialWithId(materialId1, "Сталь");
        FactoryMaterials factoryMaterials1 = new FactoryMaterials(factoryId, fMaterial1, 3L);

        Material fMaterial2 = materialWithId(materialId2, "Кожа");
        FactoryMaterials factoryMaterials2 = new FactoryMaterials(factoryId, fMaterial2, 6L);

        when(processedOrderRepository.existsById(orderId)).thenReturn(false);
        when(factoryMaterialService.getFactoryMaterials(factoryId))
                .thenReturn(List.of(factoryMaterials1, factoryMaterials2));

        reservationService.processReservation(command);

        verify(processedOrderRepository).save(any(ProcessedOrder.class));
        verify(accountingService, times(2)).supplyMaterial(materialCaptor.capture(), materialCaptor.capture(), any());
        verify(accountingService, times(2)).spendMaterialForOrder(materialCaptor.capture(), materialCaptor.capture(), any());
        verify(outboxService).createReservation(new MaterialReservedEvent(orderId));

        List<Long> capturedArguments = materialCaptor.getAllValues();
        assertEquals(materialId1, capturedArguments.get(0));
        assertEquals(2L, capturedArguments.get(1));
        assertEquals(materialId2, capturedArguments.get(2));
        assertEquals(4L, capturedArguments.get(3));
        assertEquals(materialId1, capturedArguments.get(4));
        assertEquals(quantity1, capturedArguments.get(5));
        assertEquals(materialId2, capturedArguments.get(6));
        assertEquals(quantity2, capturedArguments.get(7));

        assertEquals(0L, factoryMaterials1.getQuantity());
        assertEquals(0L, factoryMaterials2.getQuantity());
    }

    @Test
    void shouldSkipWhenOrderAlreadyProcessed() {
        Long orderId = 7L;
        MaterialReservationCommand command = new MaterialReservationCommand(
                orderId, List.of(new RequiredMaterial(1L, 5L)), 2L
        );

        when(processedOrderRepository.existsById(orderId)).thenReturn(true);

        reservationService.processReservation(command);

        verify(processedOrderRepository, never()).save(any());
        verifyNoInteractions(factoryMaterialService, accountingService, outboxService);
    }

    private Material materialWithId(Long id, String name) {
        Material material = new Material(name);
        ReflectionTestUtils.setField(material, "id", id);
        return material;
    }
}

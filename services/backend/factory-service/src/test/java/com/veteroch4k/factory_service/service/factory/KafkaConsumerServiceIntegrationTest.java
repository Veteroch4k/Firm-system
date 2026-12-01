package com.veteroch4k.factory_service.service.factory;

import com.veteroch4k.factory_service.BaseIntegrationTest;
import com.veteroch4k.factory_service.TestContainerCfg.TestSagaListener;
import com.veteroch4k.factory_service.models.ProductManufacturingInfo;
import com.veteroch4k.factory_service.models.commands.MaterialReservationCommand;
import com.veteroch4k.factory_service.models.commands.SignOrderCommand;
import com.veteroch4k.factory_service.models.commands.ToolReservationCommand;
import com.veteroch4k.factory_service.models.events.MaterialReservedEvent;
import com.veteroch4k.factory_service.models.events.OrderCreatedEvent;
import com.veteroch4k.factory_service.models.events.ToolReservedEvent;
import com.veteroch4k.factory_service.models.factories.Factory;
import com.veteroch4k.factory_service.models.factories.FactoryOrder;
import com.veteroch4k.factory_service.models.factories.OrderStatus;
import com.veteroch4k.factory_service.models.operations.Operation;
import com.veteroch4k.factory_service.models.operations.OperationMaterials;
import com.veteroch4k.factory_service.models.operations.OperationTools;
import com.veteroch4k.factory_service.models.operations.OperationToolsId;
import com.veteroch4k.factory_service.models.outbox.OutboxEvent;
import com.veteroch4k.factory_service.models.outbox.OutboxStatus;
import com.veteroch4k.factory_service.repository.OutboxEventRepository;
import com.veteroch4k.factory_service.repository.factories.FactoryOrderRepository;
import com.veteroch4k.factory_service.repository.factories.FactoryRepository;
import com.veteroch4k.factory_service.repository.operations.OpMaterialsRepository;
import com.veteroch4k.factory_service.repository.operations.OperationRepository;
import com.veteroch4k.factory_service.repository.operations.OperationToolsRepository;
import com.veteroch4k.factory_service.services.ProductServiceClient;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Duration;
import java.util.List;

import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class KafkaConsumerServiceIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private KafkaTemplate<String, Object> kafkaTemplate;

    @Autowired
    private TestSagaListener testSagaListener;

    @Autowired
    private FactoryRepository factoryRepository;

    @Autowired
    private OperationRepository operationRepository;

    @Autowired
    private OpMaterialsRepository opMaterialsRepository;

    @Autowired
    private OperationToolsRepository opToolsRepository;

    @Autowired
    private FactoryOrderRepository factoryOrderRepository;

    @Autowired
    private OutboxEventRepository outboxEventRepository;

    @MockitoBean
    private ProductServiceClient productServiceClient;

    private Factory savedFactory;
    private Operation savedOperation;

    @BeforeEach
    void setUpData() {
        testSagaListener.clear();
        savedFactory = factoryRepository.save(new Factory("Каркасный цех"));
        savedOperation = operationRepository.save(new Operation("Сборка каркаса", 10L, savedFactory));
        opMaterialsRepository.save(new OperationMaterials(savedOperation, 1L, 5L));
        opToolsRepository.save(new OperationTools(new OperationToolsId(savedOperation.getId(), 7L), 6L));
    }

    @AfterEach
    void tearDown() {
        outboxEventRepository.deleteAll();
        factoryOrderRepository.deleteAll();
        opToolsRepository.deleteAll();
        opMaterialsRepository.deleteAll();
        operationRepository.deleteAll();
        factoryRepository.deleteAll();
        testSagaListener.clear();
    }

    @Test
    void shouldCompleteSagaAndSendSignOrderCommand() throws InterruptedException {
        Long orderId = 100L;
        Long productId = 2L;

        when(productServiceClient.getManufacturingInfo(productId)).thenReturn(
                new ProductManufacturingInfo(productId, "Каркас", 1L, savedFactory.getId(), savedOperation.getId())
        );

        kafkaTemplate.send("order-events", String.valueOf(orderId), new OrderCreatedEvent(orderId, productId, 10L));

        MaterialReservationCommand materialCmd = testSagaListener.pollMaterialCommand(10);
        ToolReservationCommand toolCmd = testSagaListener.pollToolCommand(10);

        assertNotNull(materialCmd);
        assertEquals(orderId, materialCmd.orderId());
        assertEquals(savedFactory.getId(), materialCmd.factoryId());
        assertEquals(1, materialCmd.materials().size());
        assertEquals(1L, materialCmd.materials().get(0).materialId());
        assertEquals(5L, materialCmd.materials().get(0).quantity());

        assertNotNull(toolCmd);
        assertEquals(orderId, toolCmd.orderId());
        assertEquals(savedFactory.getId(), toolCmd.factoryId());
        assertEquals(1, toolCmd.tools().size());
        assertEquals(7L, toolCmd.tools().get(0).toolType());
        assertEquals(6L, toolCmd.tools().get(0).quantity());

        FactoryOrder pendingOrder = factoryOrderRepository.findById(orderId).orElseThrow();
        assertEquals(OrderStatus.PENDING_RESOURCES, pendingOrder.getStatus());
        assertFalse(pendingOrder.isMaterialsReserved());
        assertFalse(pendingOrder.isToolsReserved());

        kafkaTemplate.send("warehouse-events", String.valueOf(orderId), new MaterialReservedEvent(orderId));

        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> {
            FactoryOrder afterMaterials = factoryOrderRepository.findById(orderId).orElseThrow();
            assertTrue(afterMaterials.isMaterialsReserved());
            assertFalse(afterMaterials.isToolsReserved());
            assertEquals(OrderStatus.PENDING_RESOURCES, afterMaterials.getStatus());
        });
        assertNull(testSagaListener.pollSignOrderCommand(1));

        kafkaTemplate.send("toolwarehouse-events", String.valueOf(orderId), new ToolReservedEvent(orderId));

        SignOrderCommand signCmd = testSagaListener.pollSignOrderCommand(10);
        assertNotNull(signCmd);
        assertEquals(orderId, signCmd.orderId());

        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> {
            FactoryOrder completed = factoryOrderRepository.findById(orderId).orElseThrow();
            assertEquals(OrderStatus.READY_FOR_PRODUCTION, completed.getStatus());
            assertTrue(completed.isMaterialsReserved());
            assertTrue(completed.isToolsReserved());

            List<OutboxEvent> events = outboxEventRepository.findAll();
            assertEquals(3, events.size());
            assertTrue(events.stream().allMatch(e -> e.getStatus() == OutboxStatus.SENT));
        });
    }

    @Test
    void shouldIgnoreDuplicateOrderCreatedEvent() throws InterruptedException {
        Long orderId = 200L;
        Long sentinelOrderId = 201L;
        Long productId = 20L;
        Long sentinelProductId = 21L;

        when(productServiceClient.getManufacturingInfo(productId)).thenReturn(
                new ProductManufacturingInfo(productId, "Каркас", 1L, savedFactory.getId(), savedOperation.getId())
        );
        when(productServiceClient.getManufacturingInfo(sentinelProductId)).thenReturn(
                new ProductManufacturingInfo(sentinelProductId, "Каркас-2", 1L, savedFactory.getId(), savedOperation.getId())
        );

        String sameKey = "same-partition-key";
        kafkaTemplate.send("order-events", sameKey, new OrderCreatedEvent(orderId, productId, 3L));
        kafkaTemplate.send("order-events", sameKey, new OrderCreatedEvent(orderId, productId, 3L));
        kafkaTemplate.send("order-events", sameKey, new OrderCreatedEvent(sentinelOrderId, sentinelProductId, 1L));

        MaterialReservationCommand firstMat = testSagaListener.pollMaterialCommand(10);
        MaterialReservationCommand secondMat = testSagaListener.pollMaterialCommand(10);
        ToolReservationCommand firstTool = testSagaListener.pollToolCommand(10);
        ToolReservationCommand secondTool = testSagaListener.pollToolCommand(10);

        assertNotNull(firstMat);
        assertNotNull(secondMat);
        assertNotNull(firstTool);
        assertNotNull(secondTool);
        assertEquals(orderId, firstMat.orderId());
        assertEquals(sentinelOrderId, secondMat.orderId());

        verify(productServiceClient, times(1)).getManufacturingInfo(productId);
        assertEquals(2, factoryOrderRepository.count());
        assertEquals(4, outboxEventRepository.count());
    }

    @Test
    void shouldIgnoreDuplicateReservationEvents() throws InterruptedException {
        Long orderId = 300L;
        Long productId = 30L;

        when(productServiceClient.getManufacturingInfo(productId)).thenReturn(
                new ProductManufacturingInfo(productId, "Каркас", 1L, savedFactory.getId(), savedOperation.getId())
        );

        kafkaTemplate.send("order-events", String.valueOf(orderId), new OrderCreatedEvent(orderId, productId, 2L));
        assertNotNull(testSagaListener.pollMaterialCommand(10));
        assertNotNull(testSagaListener.pollToolCommand(10));

        kafkaTemplate.send("warehouse-events", String.valueOf(orderId), new MaterialReservedEvent(orderId));
        kafkaTemplate.send("warehouse-events", String.valueOf(orderId), new MaterialReservedEvent(orderId));
        kafkaTemplate.send("toolwarehouse-events", String.valueOf(orderId), new ToolReservedEvent(orderId));
        kafkaTemplate.send("toolwarehouse-events", String.valueOf(orderId), new ToolReservedEvent(orderId));

        SignOrderCommand signCmd = testSagaListener.pollSignOrderCommand(10);
        assertNotNull(signCmd);
        assertEquals(orderId, signCmd.orderId());

        assertNull(testSagaListener.pollSignOrderCommand(1));

        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> {
            List<OutboxEvent> events = outboxEventRepository.findAll();
            assertEquals(3, events.size());
            assertTrue(events.stream().allMatch(e -> e.getStatus() == OutboxStatus.SENT));
        });
    }
}

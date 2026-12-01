package com.veteroch4k.warehouse.service;

import com.veteroch4k.warehouse.BaseIntegrationTest;
import com.veteroch4k.warehouse.TestContainerCfg;
import com.veteroch4k.warehouse.models.FactoryMaterials;
import com.veteroch4k.warehouse.models.Material;
import com.veteroch4k.warehouse.models.MaterialAccounting;
import com.veteroch4k.warehouse.models.MovementType;
import com.veteroch4k.warehouse.models.OutboxEvent;
import com.veteroch4k.warehouse.models.OutboxStatus;
import com.veteroch4k.warehouse.models.commands.MaterialReservationCommand;
import com.veteroch4k.warehouse.models.commands.RequiredMaterial;
import com.veteroch4k.warehouse.models.events.MaterialReservedEvent;
import com.veteroch4k.warehouse.repositories.FactoryMaterialsRepository;
import com.veteroch4k.warehouse.repositories.MaterialAccountingRepository;
import com.veteroch4k.warehouse.repositories.MaterialRepository;
import com.veteroch4k.warehouse.repositories.OutboxEventRepository;
import com.veteroch4k.warehouse.repositories.ProcessedOrderRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.KafkaTemplate;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

public class KafkaConsumerServiceIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private KafkaTemplate<String, Object> kafkaTemplate;

    @Autowired
    private MaterialRepository materialRepository;

    @Autowired
    private FactoryMaterialsRepository factoryMaterialsRepository;

    @Autowired
    private MaterialAccountingRepository materialAccountingRepository;

    @Autowired
    private OutboxEventRepository outboxEventRepository;

    @Autowired
    private ProcessedOrderRepository processedOrderRepository;

    @Autowired
    private TestContainerCfg.TestMaterialReservedListener materialReservedListener;

    @AfterEach
    void tearDown() {
        materialAccountingRepository.deleteAll();
        factoryMaterialsRepository.deleteAll();
        materialRepository.deleteAll();
        outboxEventRepository.deleteAll();
        processedOrderRepository.deleteAll();
        materialReservedListener.clear();
    }

    @Test
    void shouldReserveMaterialsAndPublishEvent() throws InterruptedException {
        Material steel = materialRepository.save(new Material("Сталь"));
        FactoryMaterials balance = factoryMaterialsRepository.save(new FactoryMaterials(1L, steel, 10L));

        Long orderId = 15L;
        MaterialReservationCommand command = new MaterialReservationCommand(
                orderId,
                List.of(new RequiredMaterial(steel.getId(), 4L)),
                1L
        );

        kafkaTemplate.send("warehouse-commands", String.valueOf(orderId), command);

        MaterialReservedEvent event = materialReservedListener.poll(10, TimeUnit.SECONDS);
        assertThat(event).isNotNull();
        assertThat(event.orderId()).isEqualTo(orderId);

        FactoryMaterials updated = factoryMaterialsRepository.findById(balance.getId()).orElseThrow();
        assertThat(updated.getQuantity()).isEqualTo(6L);

        List<MaterialAccounting> movements = materialAccountingRepository.findAll();
        assertThat(movements).hasSize(1);
        assertThat(movements.getFirst().getType()).isEqualTo(MovementType.OUTCOME);
        assertThat(movements.getFirst().getQuantity()).isEqualTo(4L);

        assertThat(processedOrderRepository.existsById(orderId)).isTrue();

        await()
                .atMost(Duration.ofSeconds(5))
                .pollInterval(Duration.ofMillis(100))
                .untilAsserted(() -> {
                    List<OutboxEvent> outboxEvents = outboxEventRepository.findAll();
                    assertThat(outboxEvents).hasSize(1);
                    assertThat(outboxEvents.getFirst().getStatus()).isEqualTo(OutboxStatus.SENT);
                });
    }

    @Test
    void shouldSupplyDeficitWhenNotEnoughMaterials() throws InterruptedException {
        Material steel = materialRepository.save(new Material("Сталь"));
        FactoryMaterials balance = factoryMaterialsRepository.save(new FactoryMaterials(1L, steel, 3L));

        Long orderId = 20L;
        MaterialReservationCommand command = new MaterialReservationCommand(
                orderId,
                List.of(new RequiredMaterial(steel.getId(), 5L)),
                1L
        );

        kafkaTemplate.send("warehouse-commands", String.valueOf(orderId), command);

        MaterialReservedEvent event = materialReservedListener.poll(10, TimeUnit.SECONDS);
        assertThat(event).isNotNull();
        assertThat(event.orderId()).isEqualTo(orderId);

        FactoryMaterials updated = factoryMaterialsRepository.findById(balance.getId()).orElseThrow();
        assertThat(updated.getQuantity()).isEqualTo(0L);

        List<MaterialAccounting> movements = materialAccountingRepository.findAll();
        assertThat(movements).hasSize(2);
        assertThat(movements)
                .anySatisfy(m -> {
                    assertThat(m.getType()).isEqualTo(MovementType.INCOME);
                    assertThat(m.getQuantity()).isEqualTo(2L);
                })
                .anySatisfy(m -> {
                    assertThat(m.getType()).isEqualTo(MovementType.OUTCOME);
                    assertThat(m.getQuantity()).isEqualTo(5L);
                });

        await()
                .atMost(Duration.ofSeconds(5))
                .pollInterval(Duration.ofMillis(100))
                .untilAsserted(() -> {
                    List<OutboxEvent> outboxEvents = outboxEventRepository.findAll();
                    assertThat(outboxEvents).hasSize(1);
                    assertThat(outboxEvents.getFirst().getStatus()).isEqualTo(OutboxStatus.SENT);
                });
    }

    @Test
    void shouldIgnoreDuplicateCommand() throws InterruptedException {
        Material steel = materialRepository.save(new Material("Сталь"));
        FactoryMaterials balance = factoryMaterialsRepository.save(new FactoryMaterials(1L, steel, 10L));

        MaterialReservationCommand duplicateCmd = new MaterialReservationCommand(
                99L,
                List.of(new RequiredMaterial(steel.getId(), 3L)),
                1L
        );
        MaterialReservationCommand nextCmd = new MaterialReservationCommand(
                100L,
                List.of(new RequiredMaterial(steel.getId(), 2L)),
                1L
        );

        // Один ключ "1" гарантирует строгий порядок обработки в одной партиции
        kafkaTemplate.send("warehouse-commands", "1", duplicateCmd);
        kafkaTemplate.send("warehouse-commands", "1", duplicateCmd);
        kafkaTemplate.send("warehouse-commands", "1", nextCmd);

        MaterialReservedEvent first = materialReservedListener.poll(10, TimeUnit.SECONDS);
        MaterialReservedEvent second = materialReservedListener.poll(10, TimeUnit.SECONDS);

        assertThat(first).isNotNull();
        assertThat(first.orderId()).isEqualTo(99L);
        assertThat(second).isNotNull();
        assertThat(second.orderId()).isEqualTo(100L);

        // 10 - 3 (один раз!) - 2 = 5
        FactoryMaterials updated = factoryMaterialsRepository.findById(balance.getId()).orElseThrow();
        assertThat(updated.getQuantity()).isEqualTo(5L);
        assertThat(processedOrderRepository.count()).isEqualTo(2L);

        await()
                .atMost(Duration.ofSeconds(5))
                .pollInterval(Duration.ofMillis(100))
                .untilAsserted(() -> {
                    List<OutboxEvent> outboxEvents = outboxEventRepository.findAll();
                    assertThat(outboxEvents).hasSize(2);
                    assertThat(outboxEvents).allMatch(e -> e.getStatus() == OutboxStatus.SENT);
                });
    }
}

package com.veteroch4k.toolwarehouse.service;

import com.veteroch4k.toolwarehouse.BaseIntegrationTest;
import com.veteroch4k.toolwarehouse.TestContainerCfg;
import com.veteroch4k.toolwarehouse.models.FactoryTools;
import com.veteroch4k.toolwarehouse.models.MovementType;
import com.veteroch4k.toolwarehouse.models.ToolAccounting;
import com.veteroch4k.toolwarehouse.models.ToolType;
import com.veteroch4k.toolwarehouse.models.commands.RequiredTools;
import com.veteroch4k.toolwarehouse.models.commands.ToolReservationCommand;
import com.veteroch4k.toolwarehouse.models.events.ToolReservedEvent;
import com.veteroch4k.toolwarehouse.models.outbox.OutboxEvent;
import com.veteroch4k.toolwarehouse.models.outbox.OutboxStatus;
import com.veteroch4k.toolwarehouse.repositories.FactoryToolsRepository;
import com.veteroch4k.toolwarehouse.repositories.OutboxEventRepository;
import com.veteroch4k.toolwarehouse.repositories.ProcessedOrderRepository;
import com.veteroch4k.toolwarehouse.repositories.ToolAccountingRepository;
import com.veteroch4k.toolwarehouse.repositories.ToolTypeRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.KafkaTemplate;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

public class KafkaConsumerIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private KafkaTemplate<String, Object> kafkaTemplate;

    @Autowired
    private ToolTypeRepository toolTypeRepository;

    @Autowired
    private FactoryToolsRepository factoryToolsRepository;

    @Autowired
    private ToolAccountingRepository toolAccountingRepository;

    @Autowired
    private OutboxEventRepository outboxEventRepository;

    @Autowired
    private ProcessedOrderRepository processedOrderRepository;

    @Autowired
    private TestContainerCfg.TestToolReservedListener toolReservedListener;

    @AfterEach
    void tearDown() {
        toolAccountingRepository.deleteAll();
        factoryToolsRepository.deleteAll();
        toolTypeRepository.deleteAll();
        outboxEventRepository.deleteAll();
        processedOrderRepository.deleteAll();
        toolReservedListener.clear();
    }

    @Test
    void shouldReserveToolsAndPublishEvent() throws InterruptedException {
        ToolType hammer = toolTypeRepository.save(new ToolType("Молоток", "Стальной"));
        FactoryTools balance = factoryToolsRepository.save(new FactoryTools(2L, hammer, 10L));

        Long orderId = 1L;
        ToolReservationCommand command = new ToolReservationCommand(
                orderId,
                List.of(new RequiredTools(hammer.getId(), 4L)),
                2L
        );

        kafkaTemplate.send("toolwarehouse-commands", String.valueOf(orderId), command);

        ToolReservedEvent event = toolReservedListener.poll(10, TimeUnit.SECONDS);
        assertThat(event).isNotNull();
        assertThat(event.orderId()).isEqualTo(orderId);

        FactoryTools updated = factoryToolsRepository.findById(balance.getId()).orElseThrow();
        assertThat(updated.getQuantity()).isEqualTo(6L);

        List<ToolAccounting> movements = toolAccountingRepository.findAll();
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
    void shouldSupplyDeficitWhenNotEnoughTools() throws InterruptedException {
        ToolType drill = toolTypeRepository.save(new ToolType("Дрель", "Ударная"));
        FactoryTools balance = factoryToolsRepository.save(new FactoryTools(2L, drill, 3L));

        Long orderId = 20L;
        ToolReservationCommand command = new ToolReservationCommand(
                orderId,
                List.of(new RequiredTools(drill.getId(), 5L)),
                2L
        );

        kafkaTemplate.send("toolwarehouse-commands", String.valueOf(orderId), command);

        ToolReservedEvent event = toolReservedListener.poll(10, TimeUnit.SECONDS);
        assertThat(event).isNotNull();
        assertThat(event.orderId()).isEqualTo(orderId);

        FactoryTools updated = factoryToolsRepository.findById(balance.getId()).orElseThrow();
        assertThat(updated.getQuantity()).isEqualTo(0L);

        List<ToolAccounting> movements = toolAccountingRepository.findAll();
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
        ToolType hammer = toolTypeRepository.save(new ToolType("Молоток", "Стальной"));
        FactoryTools balance = factoryToolsRepository.save(new FactoryTools(2L, hammer, 10L));

        ToolReservationCommand duplicateCmd = new ToolReservationCommand(
                99L,
                List.of(new RequiredTools(hammer.getId(), 3L)),
                2L
        );
        ToolReservationCommand nextCmd = new ToolReservationCommand(
                100L,
                List.of(new RequiredTools(hammer.getId(), 2L)),
                2L
        );

        kafkaTemplate.send("toolwarehouse-commands", "2", duplicateCmd);
        kafkaTemplate.send("toolwarehouse-commands", "2", duplicateCmd);
        kafkaTemplate.send("toolwarehouse-commands", "2", nextCmd);

        ToolReservedEvent first = toolReservedListener.poll(10, TimeUnit.SECONDS);
        ToolReservedEvent second = toolReservedListener.poll(10, TimeUnit.SECONDS);

        assertThat(first).isNotNull();
        assertThat(first.orderId()).isEqualTo(99L);
        assertThat(second).isNotNull();
        assertThat(second.orderId()).isEqualTo(100L);

        FactoryTools updated = factoryToolsRepository.findById(balance.getId()).orElseThrow();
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

package com.veteroch4k.employers.service;

import com.veteroch4k.employers.BaseIntegrationTest;
import com.veteroch4k.employers.TestContainerCfg;
import com.veteroch4k.employers.models.Employer;
import com.veteroch4k.employers.models.commands.SignOrderCommand;
import com.veteroch4k.employers.models.events.OrderReadyEvent;
import com.veteroch4k.employers.repositories.EmployerRepository;
import com.veteroch4k.employers.repositories.EmployerSignRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.KafkaTemplate;

import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

public class KafkaConsumerServiceIntegrationTests extends BaseIntegrationTest {

    @Autowired
    private KafkaTemplate<String, Object> kafkaTemplate;

    @Autowired
    private EmployerRepository employerRepository;

    @Autowired
    private EmployerSignRepository employerSignRepository;

    @Autowired
    private TestContainerCfg.TestOrderReadyListener orderReadyListener;

    @AfterEach
    void tearDown() {
        employerSignRepository.deleteAll();
        employerRepository.deleteAll();
        orderReadyListener.clear();
    }

    @Test
    void shouldSignOrderAndPublishOrderReadyEvent() throws InterruptedException {
        employerRepository.save(new Employer("Виктор"));
        Long orderId = 1L;

        kafkaTemplate.send("employer-events", String.valueOf(orderId), new SignOrderCommand(orderId));

        OrderReadyEvent event = orderReadyListener.poll(10, TimeUnit.SECONDS);

        assertThat(event).isNotNull();
        assertThat(event.orderId()).isEqualTo(orderId);
        assertThat(employerSignRepository.existsByOrderId(orderId)).isTrue();
        assertThat(employerSignRepository.count()).isEqualTo(1);
    }

    @Test
    void shouldBeIdempotentWhenDuplicateCommandReceived() throws InterruptedException {
        employerRepository.save(new Employer("Виктор"));
        Long orderId = 42L;

        SignOrderCommand command = new SignOrderCommand(orderId);
        kafkaTemplate.send("employer-events", String.valueOf(orderId), command);

        OrderReadyEvent firstEvent = orderReadyListener.poll(10, TimeUnit.SECONDS);
        assertThat(firstEvent).isNotNull();

        kafkaTemplate.send("employer-events", String.valueOf(orderId), command);
        OrderReadyEvent secondEvent = orderReadyListener.poll(10, TimeUnit.SECONDS);
        assertThat(secondEvent).isNotNull();
        assertThat(secondEvent.orderId()).isEqualTo(orderId);

        assertThat(employerSignRepository.count()).isEqualTo(1);
    }
}

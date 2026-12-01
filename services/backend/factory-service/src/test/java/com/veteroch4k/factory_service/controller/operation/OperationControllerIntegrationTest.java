package com.veteroch4k.factory_service.controller.operation;

import com.veteroch4k.factory_service.BaseIntegrationTest;
import com.veteroch4k.factory_service.dto.operation.OperationRequest;
import com.veteroch4k.factory_service.models.factories.Factory;
import com.veteroch4k.factory_service.models.operations.Operation;
import com.veteroch4k.factory_service.repository.factories.FactoryRepository;
import com.veteroch4k.factory_service.repository.operations.OperationRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

public class OperationControllerIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private OperationRepository operationRepository;

    @Autowired
    private FactoryRepository factoryRepository;

    @AfterEach
    void tearDown() {
        operationRepository.deleteAll();
        factoryRepository.deleteAll();
    }

    @Test
    void shouldCreateOperation() {
        Factory f = factoryRepository.save(new Factory("factory"));

        String name = "test";
        OperationRequest op = new OperationRequest(name, 1L, f.getId());

        given()
                .header("Authorization", "Bearer dummy-token")
                .contentType("application/json")
                .body(op)
        .when()
                .post("/api/operation")
        .then()
                .statusCode(201)
                .body("name", equalTo(name))
                .body("factory.id", equalTo(f.getId().intValue()));
    }

    @Test
    void shouldUpdateOperation() {
        Factory f1 = factoryRepository.save(new Factory("factory1"));
        Factory f2 = factoryRepository.save(new Factory("factory2"));
        Operation saved = operationRepository.save(new Operation("old", 5L, f1));

        OperationRequest updateReq = new OperationRequest("updated", 12L, f2.getId());

        given()
                .header("Authorization", "Bearer dummy-token")
                .contentType("application/json")
                .body(updateReq)
        .when()
                .put("/api/operation/{id}", saved.getId())
        .then()
                .statusCode(204);

        Operation updated = operationRepository.findWithFactoryById(saved.getId()).orElseThrow();
        assertEquals("updated", updated.getName());
        assertEquals(12L, updated.getDuration());
        assertEquals(f2.getId(), updated.getFactory().getId());
    }

    @Test
    void shouldDeleteOperation() {
        Factory f = factoryRepository.save(new Factory("factory"));
        Operation saved = operationRepository.save(new Operation("toDelete", 3L, f));

        given()
                .header("Authorization", "Bearer dummy-token")
        .when()
                .delete("/api/operation/{id}", saved.getId())
        .then()
                .statusCode(204);

        assertFalse(operationRepository.existsById(saved.getId()));
    }
}

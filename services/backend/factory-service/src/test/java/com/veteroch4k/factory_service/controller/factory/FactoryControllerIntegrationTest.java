package com.veteroch4k.factory_service.controller.factory;

import com.veteroch4k.factory_service.BaseIntegrationTest;
import com.veteroch4k.factory_service.models.factories.Factory;
import com.veteroch4k.factory_service.models.operations.Operation;
import com.veteroch4k.factory_service.repository.factories.FactoryRepository;
import com.veteroch4k.factory_service.repository.operations.OperationRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

public class FactoryControllerIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private FactoryRepository factoryRepository;

    @Autowired
    private OperationRepository operationRepository;

    @AfterEach
    void tearDown() {
        operationRepository.deleteAll();
        factoryRepository.deleteAll();
    }

    @Test
    void shouldGetFactories() {
        Factory f1 = factoryRepository.save(new Factory("factory1"));
        factoryRepository.save(new Factory("factory2"));
        factoryRepository.save(new Factory("factory3"));
        factoryRepository.save(new Factory("factory4"));
        factoryRepository.save(new Factory("factory5"));
        operationRepository.save(new Operation("op1", 5L, f1));

        given()
                .header("Authorization", "Bearer dummy-token")
                .contentType("application/json")
                .param("page", "0")
                .param("size", "3")
        .when()
                .get("/api/factory/all")
        .then()
                .statusCode(200)
                .body("content.size()", equalTo(3))
                .body("content[0].name", equalTo("factory1"))
                .body("content[0].operations.size()", equalTo(1))
                .body("content[0].operations[0].name", equalTo("op1"));
    }

    @Test
    void shouldGetFactoryById() {
        Factory factory = factoryRepository.save(new Factory("Цех сборки"));
        operationRepository.save(new Operation("Сборка", 10L, factory));

        given()
                .header("Authorization", "Bearer dummy-token")
                .contentType("application/json")
        .when()
                .get("/api/factory/{id}", factory.getId())
        .then()
                .statusCode(200)
                .body("id", equalTo(factory.getId().intValue()))
                .body("name", equalTo("Цех сборки"))
                .body("operations.size()", equalTo(1))
                .body("operations[0].name", equalTo("Сборка"));
    }
}
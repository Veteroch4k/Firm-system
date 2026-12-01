package com.veteroch4k.toolwarehouse.controller;

import com.veteroch4k.toolwarehouse.BaseIntegrationTest;
import com.veteroch4k.toolwarehouse.dto.ToolRequest;
import com.veteroch4k.toolwarehouse.models.Tool;
import com.veteroch4k.toolwarehouse.models.ToolType;
import com.veteroch4k.toolwarehouse.repositories.ToolRepository;
import com.veteroch4k.toolwarehouse.repositories.ToolTypeRepository;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

public class ToolControllerIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private ToolRepository toolRepository;

    @Autowired
    private ToolTypeRepository toolTypeRepository;


    @AfterEach
    void tearDown() {
        toolRepository.deleteAll();
        toolTypeRepository.deleteAll();
    }

    @Test
    void shouldGetToolsByTypeName() {
        String expectedName = "testTool";
        String notExpectedName = "Not expected";

        ToolType expectedType = toolTypeRepository.save(new ToolType(expectedName, null));
        ToolType notExpectedType = toolTypeRepository.save(new ToolType(notExpectedName, null));

        toolRepository.save(new Tool(expectedType));
        toolRepository.save(new Tool(expectedType));
        toolRepository.save(new Tool(notExpectedType));

        given()
                .header("Authorization", "Bearer dummy-token")
                .contentType(ContentType.JSON)
                .param("typeName", expectedName)
        .when()
                .get("/api/tool/by-type-name")
        .then()
                .statusCode(200)
                .body("content.size()", equalTo(2))
                .body("content[0].toolType.name", equalTo(expectedName))
                .body("content[1].toolType.name", equalTo(expectedName));
    }

    @Test
    void shouldExecuteFullToolLifecycle() {

        String name1 = "Молоток";
        ToolType hammerType = toolTypeRepository.save(new ToolType(name1, null));

        String name2 = "Дрель";
        ToolType drillType = toolTypeRepository.save(new ToolType(name2, null));

        ToolRequest createRequest = new ToolRequest(hammerType.getId());

        Integer createdToolId = given()
                .header("Authorization", "Bearer dummy-token")
                .contentType(ContentType.JSON)
                .body(createRequest)
                .when()
                .post("/api/tool")
                .then()
                .statusCode(201)
                .extract().path("id");

        given()
                .header("Authorization", "Bearer dummy-token")

                .when()
                .get("/api/tool/" + createdToolId)
                .then()
                .statusCode(200)
                .body("toolType.name", equalTo(name1));

        ToolRequest updateRequest = new ToolRequest(drillType.getId());

        given()
                .header("Authorization", "Bearer dummy-token")
                .contentType(ContentType.JSON)
                .body(updateRequest)
                .when()
                .put("/api/tool/" + createdToolId)
                .then()
                .statusCode(204);

        given()
                .header("Authorization", "Bearer dummy-token")
                .when()
                .get("/api/tool/" + createdToolId)
                .then()
                .statusCode(200)
                .body("toolType.name", equalTo(name2));

        given()
                .header("Authorization", "Bearer dummy-token")
                .when()
                .delete("/api/tool/" + createdToolId)
                .then()
                .statusCode(204);

        given()
                .header("Authorization", "Bearer dummy-token")
                .when()
                .get("/api/tool/" + createdToolId)
                .then()
                .statusCode(404);
    }

}

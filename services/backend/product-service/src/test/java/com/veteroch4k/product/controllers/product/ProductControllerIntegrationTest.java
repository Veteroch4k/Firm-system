package com.veteroch4k.product.controllers.product;

import com.veteroch4k.product.BaseIntegrationTest;
import com.veteroch4k.product.models.Drawing;
import com.veteroch4k.product.models.Product;
import com.veteroch4k.product.repositories.DrawingRepository;
import com.veteroch4k.product.repositories.ProductRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

public class ProductControllerIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private DrawingRepository drawingRepository;

    @AfterEach
    void tearDown() {
        productRepository.deleteAll();
        drawingRepository.deleteAll();
    }

    @Test
    void shouldGetManufacturingInfo() {
        Drawing drawing = drawingRepository.save(new Drawing(1L, 2L));
        Product product = productRepository.save(new Product("Product Description", drawing));

        given()
                .header("Authorization", "Bearer dummy-token")
                .contentType("application/json")
        .when()
                .get("/api/product/{id}/manufacturing-info", product.getId())
        .then()
                .statusCode(200)
                .body("productId", equalTo(product.getId().intValue()))
                .body("description", equalTo("Product Description"))
                .body("drawingId", equalTo(drawing.getId().intValue()))
                .body("operationId", equalTo(1))
                .body("factoryId", equalTo(2));
    }

    @Test
    void shouldGetProductByIdWithDrawing() {
        Drawing drawing = drawingRepository.save(new Drawing(10L, 20L));
        Product product = productRepository.save(new Product("Двигатель", drawing));

        given()
                .header("Authorization", "Bearer dummy-token")
                .contentType("application/json")
        .when()
                .get("/api/product/{id}", product.getId())
        .then()
                .statusCode(200)
                .body("id", equalTo(product.getId().intValue()))
                .body("description", equalTo("Двигатель"))
                .body("drawing.id", equalTo(drawing.getId().intValue()))
                .body("drawing.operationId", equalTo(10))
                .body("drawing.factoryId", equalTo(20));
    }

    @Test
    void shouldGetAllProducts() {
        Drawing drawing = drawingRepository.save(new Drawing(3L, 4L));
        productRepository.save(new Product("Каркас 1", drawing));
        productRepository.save(new Product("Каркас 2", drawing));

        given()
                .header("Authorization", "Bearer dummy-token")
                .contentType("application/json")
        .when()
                .get("/api/product/all")
        .then()
                .statusCode(200)
                .body("content.size()", equalTo(2))
                .body("content[0].description", equalTo("Каркас 1"))
                .body("content[0].drawing.id", equalTo(drawing.getId().intValue()))
                .body("content[1].description", equalTo("Каркас 2"))
                .body("content[1].drawing.id", equalTo(drawing.getId().intValue()));
    }

    @Test
    void shouldGetDrawingById() {
        Drawing drawing = drawingRepository.save(new Drawing(7L, 8L));

        given()
                .header("Authorization", "Bearer dummy-token")
                .contentType("application/json")
        .when()
                .get("/api/drawing/{id}", drawing.getId())
        .then()
                .statusCode(200)
                .body("id", equalTo(drawing.getId().intValue()))
                .body("operationId", equalTo(7))
                .body("factoryId", equalTo(8));
    }


}

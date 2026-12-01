package com.veteroch4k.warehouse.models;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Getter
@NoArgsConstructor
@Entity
@Table(name = "processed_orders")
public class ProcessedOrder {

    public ProcessedOrder(Long orderId) {
        this.orderId = orderId;
    }

    @Id
    @Column(name = "order_id", nullable = false)
    private Long orderId;

    @Column(name = "processed_at", nullable = false)
    private Instant processedAt = Instant.now();
}

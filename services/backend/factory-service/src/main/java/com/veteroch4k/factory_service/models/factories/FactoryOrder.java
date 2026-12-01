package com.veteroch4k.factory_service.models.factories;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.domain.Persistable;

import java.time.Instant;

@Getter
@NoArgsConstructor
@Entity
@Table(name = "factory_orders")
public class FactoryOrder implements Persistable<Long> {

  public FactoryOrder(Long orderId, Long productId, Long productQuantity) {
    this.orderId = orderId;
    this.productId = productId;
    this.productQuantity = productQuantity;
    this.status = OrderStatus.PENDING_RESOURCES;
    this.materialsReserved = false;
    this.toolsReserved = false;
    this.createdAt = Instant.now();
    this.updatedAt = this.createdAt;
  }

  @Id
  @Column(name = "order_id")
  private Long orderId;

  @Column(name = "product_id", nullable = false)
  private Long productId;

  @Column(name = "product_quantity", nullable = false)
  private Long productQuantity;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private OrderStatus status;

  @Column(name = "materials_reserved", nullable = false)
  private boolean materialsReserved = false;

  @Column(name = "tools_reserved", nullable = false)
  private boolean toolsReserved = false;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt = Instant.now();

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt = Instant.now();


  public boolean markMaterialsReserved() {
    if (this.materialsReserved) {
      return false;
    }
    this.materialsReserved = true;
    this.updatedAt = Instant.now();
    return tryCompleteReservation();

  }

  public boolean markToolsReserved() {
    if (this.toolsReserved) {
      return false;
    }
    this.toolsReserved = true;
    this.updatedAt = Instant.now();
    return tryCompleteReservation();
  }


  private boolean tryCompleteReservation() {
    if (this.status == OrderStatus.PENDING_RESOURCES
            && this.materialsReserved
            && this.toolsReserved) {
      this.status = OrderStatus.READY_FOR_PRODUCTION;
      return true;
    }
    return false;
  }

  @Transient
  private boolean isNew = true;
  @Override
  public Long getId() {
    return orderId;
  }
  @Override
  public boolean isNew() {
    return isNew;
  }
  @PostLoad
  @PostPersist
  private void markNotNew() {
    this.isNew = false;
  }

}

package com.veteroch4k.order.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@NoArgsConstructor
@Getter
@Entity
@Table(name = "orders")
public class Order {

  public Order(Long productId, Long productQuantity, LocalDate orderDate, LocalDate finishDate, OrderStatus orderStatus) {
    this.productId = productId;
    this.productQuantity = productQuantity;
    this.orderDate = orderDate;
    this.finishDate = finishDate;
    this.orderStatus = orderStatus;
  }

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "product_id", nullable = false)
  private Long productId;

  @Column(name = "product_quantity", nullable = false)
  private Long productQuantity;

  @Column(name = "order_date", nullable = false)
  private LocalDate orderDate;

  @Column(name = "finish_date", nullable = false)
  private LocalDate finishDate;

  @Enumerated(EnumType.STRING)
  @JdbcTypeCode(SqlTypes.NAMED_ENUM)
  @Column(name = "status", nullable = false) @Setter
  private OrderStatus orderStatus = OrderStatus.PENDING;

}

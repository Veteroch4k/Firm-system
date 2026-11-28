package com.veteroch4k.product.models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.*;

@NoArgsConstructor
@Entity
@Getter
@Table(name = "drawings")
public class Drawing {

  public Drawing(Long operationId, Long factoryId) {
    this.operationId = operationId;
    this.factoryId = factoryId;
  }

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "op_id", nullable = false)
  private Long operationId;
  // Операции

  @Column(name = "factory_id", nullable = false)
  private Long factoryId;
  // Цех

}

package com.veteroch4k.factory_service.models.operations;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@Getter
@Entity
@Table(name = "operation_materials")
public class OperationMaterials {

  public OperationMaterials(Operation operation, Long materialId, Long quantity) {
    this.operation = operation;
    this.materialId = materialId;
    this.quantity = quantity;
  }

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "operation_id", nullable = false)
  private Operation operation;

  @Column(name = "material_id", nullable = false)
  private Long materialId;

  @Column(nullable = false)
  private Long quantity;

}

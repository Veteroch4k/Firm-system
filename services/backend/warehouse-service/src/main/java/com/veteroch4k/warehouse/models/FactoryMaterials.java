package com.veteroch4k.warehouse.models;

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

import java.time.LocalDate;


@NoArgsConstructor
@Getter
@Entity
@Table(name = "factory_materials")
public class FactoryMaterials {

  public FactoryMaterials(Long factoryId, Material material, Long quantity) {
    this.factoryId = factoryId;
    this.material = material;
    this.quantity = quantity;
  }

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "factory_id", nullable = false)
  private Long factoryId;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "material_id", nullable = false)
  private Material material;

  @Column(name = "quantity", nullable = false)
  private Long quantity;

  @Column(name = "created_at", nullable = false)
  private LocalDate createdAt = LocalDate.now();

  public void supply(long amount) {
    if (amount <= 0) {
      throw new IllegalArgumentException("Количество пополнения должно быть положительным");
    }
    this.quantity += amount;
  }

  public void spend(long amount) {
    if (amount <= 0) {
      throw new IllegalArgumentException("Количество списания должно быть положительным");
    }
    if (this.quantity < amount) {
      throw new IllegalStateException("Недостаточно материала на складе: доступно=" + this.quantity + ", требуется=" + amount);
    }
    this.quantity -= amount;
  }

}

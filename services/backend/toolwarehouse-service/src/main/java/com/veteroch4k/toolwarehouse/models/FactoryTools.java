package com.veteroch4k.toolwarehouse.models;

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
@Table(name = "factory_tools")
public class FactoryTools {

  public FactoryTools(Long factoryId, ToolType toolType, Long quantity) {
    this.factoryId = factoryId;
    this.toolType = toolType;
    this.quantity = quantity;
  }

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "factory_id",nullable = false)
  private Long factoryId;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "tooltype_id", nullable = false)
  private ToolType toolType;

  @Column(nullable = false)
  private Long quantity;

  public void supply(long amount) {
    if(amount <= 0) {
      throw new IllegalArgumentException("Количество пополнения должно быть положительным");
    }
    this.quantity += amount;
  }

  public void spend(long amount) {
    if (amount <= 0) {
      throw new IllegalArgumentException("Количество списания должно быть положительным");
    }
    if (this.quantity < amount) {
      throw new IllegalStateException("Недостаточно инструмента на складе: доступно=" + this.quantity + ", требуется=" + amount);
    }
    this.quantity -= amount;
  }
}

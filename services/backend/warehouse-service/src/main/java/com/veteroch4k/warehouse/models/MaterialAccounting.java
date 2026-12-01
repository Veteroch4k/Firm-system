package com.veteroch4k.warehouse.models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDate;

import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;


@NoArgsConstructor
@Getter
@Entity
@Table(name = "material_accounting")
public class MaterialAccounting {

  public MaterialAccounting(Material material, Long quantity, MovementType type, Long factoryId, Long employerId) {
    this.material = material;
    this.quantity = quantity;
    this.type = type;
    this.factoryId = factoryId;
    this.employerId = employerId;
  }

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "material_id", nullable = false)
  private Material material;

  @Column(nullable = false)
  private Long quantity;

  @Enumerated(EnumType.STRING)
  @JdbcTypeCode(SqlTypes.NAMED_ENUM)
  @Column(columnDefinition = "movement_type", nullable = false)
  private MovementType type;

  @Column(name = "factory_id", nullable = false)
  private Long factoryId;


  @Column(name = "employer_id", nullable = false)
  private Long employerId;


  @Column(nullable = false)
  private LocalDate date = LocalDate.now();

}



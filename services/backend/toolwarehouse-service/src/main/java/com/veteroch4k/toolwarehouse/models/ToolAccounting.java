package com.veteroch4k.toolwarehouse.models;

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
@Table(name = "tools_accounting")
public class ToolAccounting {

  public ToolAccounting(ToolType toolType, Long quantity, Long factoryId, MovementType type, Long employeeId, LocalDate date) {
    this.toolType = toolType;
    this.quantity = quantity;
    this.factoryId = factoryId;
    this.type = type;
    this.employeeId = employeeId;
    this.date = date;
  }

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "tooltype_id", nullable = false)
  private ToolType toolType;

  @Column(nullable = false)
  private Long quantity;

  @Column(name = "factory_id",nullable = false)
  private Long factoryId;

  @Enumerated(EnumType.STRING)
  @JdbcTypeCode(SqlTypes.NAMED_ENUM)
  @Column(columnDefinition = "movement_type", nullable = false)
  private MovementType type;

  @Column(name = "employee_id", nullable = false)
  private Long employeeId;

  @Column(nullable = false)
  private LocalDate date;


}

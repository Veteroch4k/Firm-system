package com.veteroch4k.factory_service.models.operations;

import com.veteroch4k.factory_service.models.factories.Factory;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@Getter
@Entity
@Table(name = "operations")
public class Operation {

  public Operation(String name, Long duration, Factory factory) {
    this.name = name;
    this.duration = duration;
    this.factory = factory;
  }

  public void update(String name, Long duration, Factory factory) {
    this.name = name;
    this.duration = duration;
    this.factory = factory;
  }

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false)
  private String name;

  @Column(nullable = false)
  private Long duration;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "factory_id", nullable = false)
  private Factory factory;


}

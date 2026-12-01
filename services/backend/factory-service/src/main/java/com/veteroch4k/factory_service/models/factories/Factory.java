package com.veteroch4k.factory_service.models.factories;

import java.util.List;

import com.veteroch4k.factory_service.models.operations.Operation;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.BatchSize;

@NoArgsConstructor
@Getter
@Entity
@Table(name = "factories")
public class Factory {

  public Factory(String name) {
    this.name = name;
  }

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false)
  private String name;

  @BatchSize(size = 20)
  @OneToMany(mappedBy = "factory",fetch = FetchType.LAZY)
  private List<Operation> operations;


}

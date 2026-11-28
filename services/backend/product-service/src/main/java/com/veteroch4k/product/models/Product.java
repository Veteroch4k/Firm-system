package com.veteroch4k.product.models;

import jakarta.persistence.*;
import lombok.*;

@NoArgsConstructor
@Getter
@Entity
@Table(name = "products")
public class Product {

  public Product(String description, Drawing drawing) {
    this.description = description;
    this.drawing = drawing;
  }

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "description", nullable = false)
  private String description;


  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "drawing_id", nullable = false)
  @Setter
  private Drawing drawing;

}

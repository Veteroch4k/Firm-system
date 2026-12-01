package com.veteroch4k.warehouse.repositories;

import com.veteroch4k.warehouse.models.FactoryMaterials;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.List;

public interface FactoryMaterialsRepository extends JpaRepository<FactoryMaterials, Long> {

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @EntityGraph(attributePaths = {"material"})
  List<FactoryMaterials> findAllByFactoryIdOrderByIdAsc(Long id);



}

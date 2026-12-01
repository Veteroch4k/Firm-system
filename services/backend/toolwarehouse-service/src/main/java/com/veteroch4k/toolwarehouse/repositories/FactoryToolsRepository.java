package com.veteroch4k.toolwarehouse.repositories;

import com.veteroch4k.toolwarehouse.models.FactoryTools;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.List;

public interface FactoryToolsRepository extends JpaRepository<FactoryTools, Long> {

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @EntityGraph(attributePaths = {"toolType"})
  List<FactoryTools> findAllByFactoryIdOrderByIdAsc(Long factoryId);

}

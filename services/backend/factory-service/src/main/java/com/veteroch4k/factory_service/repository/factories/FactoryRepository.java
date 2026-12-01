package com.veteroch4k.factory_service.repository.factories;

import com.veteroch4k.factory_service.models.factories.Factory;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface FactoryRepository extends JpaRepository<Factory, Long> {

    @EntityGraph(attributePaths = {"operations"})
    Optional<Factory> findWithOperationsById(Long id);
}

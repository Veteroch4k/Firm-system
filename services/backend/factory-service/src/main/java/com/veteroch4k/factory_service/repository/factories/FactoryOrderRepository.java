package com.veteroch4k.factory_service.repository.factories;

import com.veteroch4k.factory_service.models.factories.FactoryOrder;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface FactoryOrderRepository extends JpaRepository<FactoryOrder, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT fo FROM FactoryOrder fo WHERE fo.orderId = :orderId")
    Optional<FactoryOrder> findByIdForUpdate(@Param("orderId") Long orderId);

}

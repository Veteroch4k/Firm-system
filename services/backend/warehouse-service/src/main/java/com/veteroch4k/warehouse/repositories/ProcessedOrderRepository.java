package com.veteroch4k.warehouse.repositories;

import com.veteroch4k.warehouse.models.ProcessedOrder;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProcessedOrderRepository extends JpaRepository<ProcessedOrder, Long> {
}

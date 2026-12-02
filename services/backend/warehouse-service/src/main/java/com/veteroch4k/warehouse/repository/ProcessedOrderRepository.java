package com.veteroch4k.warehouse.repository;

import com.veteroch4k.warehouse.model.ProcessedOrder;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProcessedOrderRepository extends JpaRepository<ProcessedOrder, Long> {
}

package com.veteroch4k.toolwarehouse.repository;

import com.veteroch4k.toolwarehouse.model.ProcessedOrder;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProcessedOrderRepository extends JpaRepository<ProcessedOrder, Long> {
}

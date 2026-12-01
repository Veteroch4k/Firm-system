package com.veteroch4k.toolwarehouse.repositories;

import com.veteroch4k.toolwarehouse.models.ProcessedOrder;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProcessedOrderRepository extends JpaRepository<ProcessedOrder, Long> {
}

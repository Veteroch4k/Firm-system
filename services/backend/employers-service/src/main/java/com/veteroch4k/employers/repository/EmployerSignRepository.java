package com.veteroch4k.employers.repository;

import com.veteroch4k.employers.model.EmployerSign;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmployerSignRepository extends JpaRepository<EmployerSign, Long> {

    boolean existsByOrderId(Long orderId);
}

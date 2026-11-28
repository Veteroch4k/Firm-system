package com.veteroch4k.employers.repositories;

import com.veteroch4k.employers.models.EmployerSign;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmployerSignRepository extends JpaRepository<EmployerSign, Long> {

    boolean existsByOrderId(Long orderId);
}

package com.veteroch4k.employers.repositories;

import com.veteroch4k.employers.models.Employer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface EmployerRepository extends JpaRepository<Employer, Long> {

    @NativeQuery("SELECT * FROM employer_service.employers ORDER BY random() LIMIT 1")
    Optional<Employer> findRandom();
}

package com.veteroch4k.product.repository;

import com.veteroch4k.product.model.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {


    @EntityGraph(attributePaths = {"drawing"})
    @Override
    Optional<Product> findById(Long id);

    @EntityGraph(attributePaths = {"drawing"})
    @Override
    Page<Product> findAll(Pageable pageable);

}

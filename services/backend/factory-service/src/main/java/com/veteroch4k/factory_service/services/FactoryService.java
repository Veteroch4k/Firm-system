package com.veteroch4k.factory_service.services;

import com.veteroch4k.factory_service.dto.factory.FactoryResponse;
import com.veteroch4k.factory_service.mappers.FactoryMapper;
import com.veteroch4k.factory_service.models.factories.Factory;
import com.veteroch4k.factory_service.repository.factories.FactoryRepository;
import com.veteroch4k.firm.starter.exceptions.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class FactoryService {
    
    private final FactoryRepository factoryRepository;
    private final FactoryMapper factoryMapper;


    public Page<FactoryResponse> findAllFactories(Pageable pageable) {

        return factoryRepository.findAll(pageable).map(factoryMapper::toFactoryResponse);
    }

    public FactoryResponse findFactoryById(Long id) {

        Factory factory = factoryRepository.findWithOperationsById(id).orElseThrow(() -> {
            log.warn("Фабрика с ID: {} не найдена при запросе фабрики по ID", id);
            return new ResourceNotFoundException("Фабрика с ID: " + id + " не найдена");
        });

        return factoryMapper.toFactoryResponse(factory);
    }
}

package com.veteroch4k.factory_service.services;

import com.veteroch4k.factory_service.dto.operation.OperationRequest;
import com.veteroch4k.factory_service.dto.operation.OperationResponse;
import com.veteroch4k.factory_service.mappers.OperationMapper;
import com.veteroch4k.factory_service.models.factories.Factory;
import com.veteroch4k.factory_service.models.operations.Operation;
import com.veteroch4k.factory_service.repository.factories.FactoryRepository;
import com.veteroch4k.factory_service.repository.operations.OperationRepository;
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
public class OperationService {

    private final OperationRepository operationRepository;
    private final FactoryRepository factoryRepository;
    private final OperationMapper operationMapper;


    public Page<OperationResponse> findAllOperations(Pageable pageable) {

        return operationRepository.findAllWithFactory(pageable).map(operationMapper::toOperationResponse);

    }

    public OperationResponse findOperationById(Long id) {

        Operation operation = operationRepository.findWithFactoryById(id).orElseThrow(() -> {
            log.warn("Операция с ID: {} не найдена при запросе операции по ID", id);
            return new ResourceNotFoundException("Операция с ID: " + id + " не найдена.");
        });

        return operationMapper.toOperationResponse(operation);

    }

    @Transactional(readOnly = false)
    public OperationResponse createOperation(OperationRequest op) {

        Factory factory = factoryRepository.findById(op.factoryId()).orElseThrow(() -> {
            log.warn("(FK) Фабрика с ID: {} не найдена при создании операции", op.factoryId());
            return new ResourceNotFoundException("Ошибка внешнего ключа: Фабрики с ID: " + op.factoryId() + " не найдено!");
        });

        Operation operation = new Operation(op.name(), op.duration(), factory);
        return operationMapper.toOperationResponse(operationRepository.save(operation));

    }

    @Transactional(readOnly = false)
    public void updateOperation(Long id, OperationRequest op) {

        Operation operation = operationRepository.findById(id).orElseThrow(() -> {
            log.warn("Операция с ID: {} не найдена при обновлении операции", id);
            return new ResourceNotFoundException("Операция с ID: " + id + " не найдена.");
        });

        if (!factoryRepository.existsById(op.factoryId())) {
            log.warn("(FK) Фабрика с ID: {} не найдена при обновлении операции", op.factoryId());
            throw new ResourceNotFoundException("Ошибка внешнего ключа: Фабрики с ID: " + op.factoryId() + " не найдено!");
        }

        operation.update(op.name(), op.duration(), factoryRepository.getReferenceById(op.factoryId()));


    }

    @Transactional(readOnly = false)
    public void deleteOperation(Long id) {

        log.debug("Запрос на удаление операции ID: {}", id);

        Operation operation = operationRepository.findById(id).orElseThrow(() -> {
            log.warn("Операция с ID: {} не найдена при попытке удаления операции", id);
            return new ResourceNotFoundException("Операция с ID: " + id + " не найдена.");
        });

        operationRepository.delete(operation);

        log.debug("Успешна удалена операция ID: {}", id);



    }
}

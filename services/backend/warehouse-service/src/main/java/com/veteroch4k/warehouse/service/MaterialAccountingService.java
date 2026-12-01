package com.veteroch4k.warehouse.service;

import com.veteroch4k.warehouse.models.MaterialAccounting;
import com.veteroch4k.warehouse.models.MovementType;
import com.veteroch4k.warehouse.repositories.MaterialAccountingRepository;
import com.veteroch4k.warehouse.repositories.MaterialRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class MaterialAccountingService {

    private final MaterialAccountingRepository materialAccountingRepository;
    private final MaterialRepository materialRepository;


    @Transactional
    public void supplyMaterial(Long materialId, Long quantity, Long factoryId) {

        log.debug("Начало создания записи о поставке материалов в фабрику ID: {}.", factoryId);

        /* Пока берется хардкод сотрудник, но по хорошему случайный бы, либо указанный в параметрах */

        MaterialAccounting accounting = new MaterialAccounting(
                materialRepository.getReferenceById(materialId),
                quantity,
                MovementType.INCOME,
                factoryId,
                1L
        );

        materialAccountingRepository.save(accounting);

        log.debug("записи о поставке материалов в фабрику ID: {} успешно создана", factoryId);

    }

    @Transactional
    public void spendMaterialForOrder(Long materialId, Long quantity, Long factoryId) {

        log.debug("Резервация материалов фабрики ID: {} для заказа", factoryId);

        MaterialAccounting accounting = new MaterialAccounting(
                materialRepository.getReferenceById(materialId),
                quantity,
                MovementType.OUTCOME,
                factoryId,
                1L
        );


        materialAccountingRepository.save(accounting);

        log.debug("Резервация материалов фабрики ID: {} для заказа прошла успешно", factoryId);

    }



}

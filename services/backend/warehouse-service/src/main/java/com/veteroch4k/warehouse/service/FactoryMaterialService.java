package com.veteroch4k.warehouse.service;

import com.veteroch4k.warehouse.models.FactoryMaterials;
import com.veteroch4k.warehouse.repositories.FactoryMaterialsRepository;
import com.veteroch4k.warehouse.repositories.MaterialRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;


@Service
@RequiredArgsConstructor
public class FactoryMaterialService {

    private final FactoryMaterialsRepository factoryMaterialsRepository;
    private final MaterialRepository materialRepository;

    public List<FactoryMaterials> getFactoryMaterials(Long factoryId) {
        return factoryMaterialsRepository.findAllByFactoryIdOrderByIdAsc(factoryId);
    }

    public FactoryMaterials createEmptyBalance(Long factoryId, Long materialId) {
        FactoryMaterials balance = new FactoryMaterials(
                factoryId,
                materialRepository.getReferenceById(materialId),
                0L
        );
        return factoryMaterialsRepository.save(balance);
    }

}

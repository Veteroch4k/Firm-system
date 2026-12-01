package com.veteroch4k.warehouse.service;

import com.veteroch4k.firm.starter.exceptions.ResourceNotFoundException;
import com.veteroch4k.warehouse.dto.MaterialRequest;
import com.veteroch4k.warehouse.dto.MaterialResponse;
import com.veteroch4k.warehouse.models.Material;
import com.veteroch4k.warehouse.repositories.MaterialRepository;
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
public class MaterialService {


    private final MaterialRepository materialRepository;


    public Page<MaterialResponse> findAllMaterials(Pageable pageable) {

        return materialRepository.findAll(pageable).map(this::toResponse);

    }

    public MaterialResponse findMaterialById(Long id) {

        Material material = materialRepository.findById(id).orElseThrow(() -> {

            log.warn("Материал с ID: {} не найден при запросе по ID", id);

            return new ResourceNotFoundException("Материал с ID: " + id + " не найден.");

        });

        return toResponse(material);

    }

    @Transactional(readOnly = false)
    public void updateMaterialById(Long id, MaterialRequest materialRequest) {

        Material material = materialRepository.findById(id)
                .orElseThrow(() -> {

                    log.warn("Материал с ID: {} не найден при запросе на обновление данных", id);
                    return new ResourceNotFoundException("Материал с ID: " + id + " не найден.");

                });

        material.setName(materialRequest.name());


    }

    @Transactional(readOnly = false)
    public MaterialResponse saveMaterial(MaterialRequest materialRequest) {

        Material material = new Material(materialRequest.name());

        return toResponse(materialRepository.save(material));

    }

    @Transactional(readOnly = false)
    public void deleteMaterialById(Long id) {

        Material material = materialRepository.findById(id)
                .orElseThrow(() -> {
                    log.warn("Материал с ID: {} не найден при запросе на удаление", id);
                    return new ResourceNotFoundException("Материал с ID: " + id + " не найден.");
                });

        materialRepository.delete(material);

    }


    private MaterialResponse toResponse(Material material) {

        return new MaterialResponse(
                material.getId(),
                material.getName()
        );


    }

}

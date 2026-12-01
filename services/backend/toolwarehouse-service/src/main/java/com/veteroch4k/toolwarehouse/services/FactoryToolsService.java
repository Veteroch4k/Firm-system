package com.veteroch4k.toolwarehouse.services;

import com.veteroch4k.toolwarehouse.models.FactoryTools;
import com.veteroch4k.toolwarehouse.repositories.FactoryToolsRepository;
import com.veteroch4k.toolwarehouse.repositories.ToolTypeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class FactoryToolsService {

    private final FactoryToolsRepository factoryToolsRepository;
    private final ToolTypeRepository toolTypeRepository;


    public List<FactoryTools> getFactoryTools(Long factoryId) {

        return factoryToolsRepository.findAllByFactoryIdOrderByIdAsc(factoryId);

    }

    public FactoryTools createEmptyBalance(Long factoryId, Long toolType) {

        FactoryTools factoryTools = new FactoryTools(
                factoryId,
                toolTypeRepository.getReferenceById(toolType),
                0L
        );

        return factoryToolsRepository.save(factoryTools);
    }
}

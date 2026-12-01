package com.veteroch4k.factory_service.repository.operations;

import com.veteroch4k.factory_service.models.operations.OperationTools;
import com.veteroch4k.factory_service.models.operations.OperationToolsId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OperationToolsRepository extends JpaRepository<OperationTools, OperationToolsId> {

    List<OperationTools> findAllByIdOperationId(Long operationId);

}

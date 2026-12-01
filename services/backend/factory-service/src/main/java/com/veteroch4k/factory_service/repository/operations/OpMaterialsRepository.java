package com.veteroch4k.factory_service.repository.operations;

import com.veteroch4k.factory_service.models.operations.OperationMaterials;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OpMaterialsRepository extends JpaRepository<OperationMaterials, Long> {

  List<OperationMaterials> getOperationMaterialsByOperationId(Long opId);

}

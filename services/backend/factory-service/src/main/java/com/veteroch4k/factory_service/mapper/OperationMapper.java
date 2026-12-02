package com.veteroch4k.factory_service.mapper;

import com.veteroch4k.factory_service.dto.operation.OperationFactoryResponse;
import com.veteroch4k.factory_service.dto.operation.OperationResponse;
import com.veteroch4k.factory_service.model.factories.Factory;
import com.veteroch4k.factory_service.model.operations.Operation;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface OperationMapper {

    OperationResponse toOperationResponse(Operation operation);

    OperationFactoryResponse toOperationFactoryResponse(Factory factory);
}

package com.veteroch4k.factory_service.mappers;

import com.veteroch4k.factory_service.dto.operation.OperationFactoryResponse;
import com.veteroch4k.factory_service.dto.operation.OperationResponse;
import com.veteroch4k.factory_service.models.factories.Factory;
import com.veteroch4k.factory_service.models.operations.Operation;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface OperationMapper {

    OperationResponse toOperationResponse(Operation operation);

    OperationFactoryResponse toOperationFactoryResponse(Factory factory);
}

package com.veteroch4k.factory_service.models.operations;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Getter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
@Embeddable
public class OperationToolsId implements Serializable {

    @Column(name = "operation_id", nullable = false)
    private Long operationId;

    @Column(name = "tooltype_id", nullable = false)
    private Long toolTypeId;

}

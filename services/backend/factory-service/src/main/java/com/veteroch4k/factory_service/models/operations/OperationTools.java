package com.veteroch4k.factory_service.models.operations;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@Entity
@Table(name = "operation_tools")
public class OperationTools {

    public OperationTools(OperationToolsId id, Long quantity) {
        this.id = id;
        this.quantity = quantity;
    }

    @EmbeddedId
    private OperationToolsId id;

    @Column(name = "quantity", nullable = false)
    private Long quantity;

}

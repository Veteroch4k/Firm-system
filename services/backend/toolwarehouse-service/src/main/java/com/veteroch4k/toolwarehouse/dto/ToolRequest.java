package com.veteroch4k.toolwarehouse.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

@Schema(description = "Запрос на создание/обновление инструмента")
public record ToolRequest (

        @Schema(description = "Идентификатор Типа Инструмента", example = "10")
        @Positive @NotNull
        Long toolTypeId
) {

}

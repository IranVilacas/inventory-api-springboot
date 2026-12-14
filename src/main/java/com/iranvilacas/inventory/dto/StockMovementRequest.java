package com.iranvilacas.inventory.dto;

import jakarta.validation.constraints.NotNull;

public record StockMovementRequest(

        @NotNull(message = "O delta de estoque é obrigatório.")
        Integer delta
) {
}

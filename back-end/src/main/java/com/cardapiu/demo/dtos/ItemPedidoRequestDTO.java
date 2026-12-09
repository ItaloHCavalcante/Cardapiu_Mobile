package com.cardapiu.demo.dtos;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record ItemPedidoRequestDTO(
        @NotNull @Positive Long produtoId,
        @NotNull @Positive Integer quantidade
) {}
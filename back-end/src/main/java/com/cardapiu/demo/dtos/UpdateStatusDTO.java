package com.cardapiu.demo.dtos;

import com.cardapiu.demo.models.StatusPedido;
import jakarta.validation.constraints.NotNull;

public record UpdateStatusDTO(
        @NotNull StatusPedido status
) {}
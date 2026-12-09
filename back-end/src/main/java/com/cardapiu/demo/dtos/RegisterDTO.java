package com.cardapiu.demo.dtos;

import jakarta.validation.constraints.NotBlank;

public record RegisterDTO(
        @NotBlank String login,
        @NotBlank String senha
) {
}
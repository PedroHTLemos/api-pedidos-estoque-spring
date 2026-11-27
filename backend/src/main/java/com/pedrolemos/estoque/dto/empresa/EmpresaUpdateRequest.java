package com.pedrolemos.estoque.dto.empresa;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Set;

public record EmpresaUpdateRequest(
        @NotBlank @Size(max = 255) String nomeFantasia,
        @NotBlank @Pattern(regexp = "^\\d{5}-?\\d{3}$", message = "CEP deve ter 8 dígitos (12345-678 ou 12345678)") String cep,
        @NotNull Set<@NotNull Long> fornecedorIds
) {}

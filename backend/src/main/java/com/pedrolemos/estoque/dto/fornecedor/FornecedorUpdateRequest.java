package com.pedrolemos.estoque.dto.fornecedor;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record FornecedorUpdateRequest(
        @NotBlank @Size(max = 255) String nome,
        @Size(max = 255) String rg,
        @Past LocalDate dataNascimento,
        @NotBlank @Email @Size(max = 255) String email,
        @NotBlank @Pattern(regexp = "^\\d{5}-?\\d{3}$", message = "CEP deve ter 8 dígitos (12345-678 ou 12345678)") String cep
) {}

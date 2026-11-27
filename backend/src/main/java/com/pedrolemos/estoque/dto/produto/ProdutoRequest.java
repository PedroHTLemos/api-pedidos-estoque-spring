package com.pedrolemos.estoque.dto.produto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record ProdutoRequest(
        @NotBlank @Size(max = 50) String sku,
        @NotBlank @Size(max = 255) String nome,
        @NotNull @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal preco,
        @NotNull Long fornecedorId
) {}

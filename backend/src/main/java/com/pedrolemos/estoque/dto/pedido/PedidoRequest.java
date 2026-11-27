package com.pedrolemos.estoque.dto.pedido;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record PedidoRequest(
        @NotNull Long empresaId,
        @NotEmpty @Size(max = 50) List<@Valid @NotNull ItemPedidoRequest> itens
) {}

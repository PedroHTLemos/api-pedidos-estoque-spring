package com.pedrolemos.estoque.dto.pedido;

import java.math.BigDecimal;

public record ItemPedidoResponse(
        Long produtoId,
        String sku,
        String nome,
        BigDecimal precoUnitario,
        int quantidade,
        BigDecimal subtotal
) {}

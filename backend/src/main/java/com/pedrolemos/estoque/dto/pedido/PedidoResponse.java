package com.pedrolemos.estoque.dto.pedido;

import com.pedrolemos.estoque.model.StatusPedido;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record PedidoResponse(
        Long id,
        EmpresaResumoPedido empresa,
        StatusPedido status,
        BigDecimal total,
        String criadoPor,
        LocalDateTime criadoEm,
        LocalDateTime canceladoEm,
        List<ItemPedidoResponse> itens
) {}

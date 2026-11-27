package com.pedrolemos.estoque.repository;

import com.pedrolemos.estoque.model.StatusPedido;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public interface PedidoRecenteView {

    Long getId();

    String getEmpresa();

    Long getQuantidadeItens();

    BigDecimal getTotal();

    StatusPedido getStatus();

    LocalDateTime getCriadoEm();
}

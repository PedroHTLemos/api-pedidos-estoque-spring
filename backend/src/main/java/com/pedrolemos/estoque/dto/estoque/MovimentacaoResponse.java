package com.pedrolemos.estoque.dto.estoque;

import com.pedrolemos.estoque.model.TipoMovimentacao;
import java.time.LocalDateTime;

public record MovimentacaoResponse(
        Long id,
        TipoMovimentacao tipo,
        int quantidade,
        int saldoApos,
        Long pedidoId,
        String observacao,
        String usuario,
        LocalDateTime criadoEm
) {}

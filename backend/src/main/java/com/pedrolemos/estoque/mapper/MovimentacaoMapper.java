package com.pedrolemos.estoque.mapper;

import com.pedrolemos.estoque.dto.estoque.MovimentacaoResponse;
import com.pedrolemos.estoque.model.MovimentacaoEstoque;

public final class MovimentacaoMapper {

    private MovimentacaoMapper() {}

    public static MovimentacaoResponse toResponse(MovimentacaoEstoque movimentacao) {
        return new MovimentacaoResponse(
                movimentacao.getId(),
                movimentacao.getTipo(),
                movimentacao.getQuantidade(),
                movimentacao.getSaldoApos(),
                movimentacao.getPedido() == null ? null : movimentacao.getPedido().getId(),
                movimentacao.getObservacao(),
                movimentacao.getUsuario(),
                movimentacao.getCriadoEm());
    }
}

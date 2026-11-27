package com.pedrolemos.estoque.mapper;

import com.pedrolemos.estoque.dto.produto.ProdutoResponse;
import com.pedrolemos.estoque.model.Produto;
import java.math.BigDecimal;
import java.math.RoundingMode;

public final class ProdutoMapper {

    private ProdutoMapper() {}

    public static BigDecimal dinheiro(BigDecimal valor) {
        return valor.setScale(2, RoundingMode.HALF_EVEN);
    }

    public static ProdutoResponse toResponse(Produto produto) {
        return new ProdutoResponse(
                produto.getId(),
                produto.getSku(),
                produto.getNome(),
                produto.getPreco(),
                produto.getEstoque(),
                produto.isAtivo(),
                FornecedorMapper.toResumo(produto.getFornecedor()),
                produto.getCriadoEm());
    }
}

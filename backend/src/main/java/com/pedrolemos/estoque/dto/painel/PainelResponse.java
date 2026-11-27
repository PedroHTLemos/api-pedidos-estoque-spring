package com.pedrolemos.estoque.dto.painel;

import com.pedrolemos.estoque.model.StatusPedido;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record PainelResponse(
        long empresas,
        FornecedoresResumo fornecedores,
        ProdutosResumo produtos,
        PedidosNoMes pedidosNoMes,
        List<ProdutoEstoqueCritico> estoqueCritico,
        List<PedidoRecente> pedidosRecentes
) {

    public record FornecedoresResumo(long total, long pessoasFisicas) {}

    public record ProdutosResumo(long ativos, long semEstoque) {}

    public record PedidosNoMes(long quantidade, BigDecimal faturado) {}

    public record ProdutoEstoqueCritico(Long id, String sku, String nome, String fornecedor, int estoque) {}

    public record PedidoRecente(
            Long id,
            String empresa,
            int quantidadeItens,
            BigDecimal total,
            StatusPedido status,
            LocalDateTime criadoEm
    ) {}
}

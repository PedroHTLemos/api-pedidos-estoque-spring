package com.pedrolemos.estoque.dto.produto;

import com.pedrolemos.estoque.dto.fornecedor.FornecedorResumo;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ProdutoResponse(
        Long id,
        String sku,
        String nome,
        BigDecimal preco,
        int estoque,
        boolean ativo,
        FornecedorResumo fornecedor,
        LocalDateTime criadoEm
) {}

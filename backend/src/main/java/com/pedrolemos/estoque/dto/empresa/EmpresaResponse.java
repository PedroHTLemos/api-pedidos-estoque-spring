package com.pedrolemos.estoque.dto.empresa;

import com.pedrolemos.estoque.dto.fornecedor.FornecedorResumo;
import java.util.List;

public record EmpresaResponse(
        Long id,
        String cnpj,
        String nomeFantasia,
        String cep,
        String uf,
        List<FornecedorResumo> fornecedores
) {}

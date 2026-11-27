package com.pedrolemos.estoque.dto.fornecedor;

import com.pedrolemos.estoque.dto.empresa.EmpresaResumo;
import java.time.LocalDate;
import java.util.List;

public record FornecedorResponse(
        Long id,
        String nome,
        String cpfCnpj,
        String rg,
        LocalDate dataNascimento,
        String email,
        String cep,
        List<EmpresaResumo> empresas
) {}

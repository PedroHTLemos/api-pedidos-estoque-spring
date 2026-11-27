package com.pedrolemos.estoque.mapper;

import com.pedrolemos.estoque.dto.empresa.EmpresaRequest;
import com.pedrolemos.estoque.dto.empresa.EmpresaResponse;
import com.pedrolemos.estoque.dto.empresa.EmpresaResumo;
import com.pedrolemos.estoque.dto.empresa.EmpresaUpdateRequest;
import com.pedrolemos.estoque.dto.fornecedor.FornecedorResumo;
import com.pedrolemos.estoque.model.Empresa;
import com.pedrolemos.estoque.validation.Documentos;
import java.util.Comparator;

public final class EmpresaMapper {

    private EmpresaMapper() {}

    public static Empresa toEntity(EmpresaRequest request) {
        Empresa empresa = new Empresa();
        empresa.setCnpj(Documentos.somenteDigitos(request.cnpj()));
        empresa.setNomeFantasia(request.nomeFantasia().trim());
        empresa.setCep(Documentos.somenteDigitos(request.cep()));
        return empresa;
    }

    public static void aplicarAtualizacao(Empresa empresa, EmpresaUpdateRequest request) {
        empresa.setNomeFantasia(request.nomeFantasia().trim());
        empresa.setCep(Documentos.somenteDigitos(request.cep()));
    }

    public static EmpresaResponse toResponse(Empresa empresa) {
        return new EmpresaResponse(
                empresa.getId(),
                empresa.getCnpj(),
                empresa.getNomeFantasia(),
                empresa.getCep(),
                empresa.getUf(),
                empresa.getFornecedores().stream()
                        .sorted(Comparator.comparing(f -> f.getId()))
                        .map(f -> new FornecedorResumo(f.getId(), f.getNome(), f.getCpfCnpj()))
                        .toList());
    }

    public static EmpresaResumo toResumo(Empresa empresa) {
        return new EmpresaResumo(empresa.getId(), empresa.getNomeFantasia(), empresa.getCnpj(), empresa.getUf());
    }
}

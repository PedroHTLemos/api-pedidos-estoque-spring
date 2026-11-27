package com.pedrolemos.estoque.mapper;

import com.pedrolemos.estoque.dto.empresa.EmpresaResumo;
import com.pedrolemos.estoque.dto.fornecedor.FornecedorRequest;
import com.pedrolemos.estoque.dto.fornecedor.FornecedorResponse;
import com.pedrolemos.estoque.dto.fornecedor.FornecedorResumo;
import com.pedrolemos.estoque.dto.fornecedor.FornecedorUpdateRequest;
import com.pedrolemos.estoque.model.Fornecedor;
import com.pedrolemos.estoque.validation.Documentos;
import java.util.Comparator;

public final class FornecedorMapper {

    private FornecedorMapper() {}

    public static Fornecedor toEntity(FornecedorRequest request) {
        Fornecedor fornecedor = new Fornecedor();
        fornecedor.setNome(request.nome().trim());
        fornecedor.setCpfCnpj(Documentos.somenteDigitos(request.cpfCnpj()));
        fornecedor.setRg(textoOuNulo(request.rg()));
        fornecedor.setDataNascimento(request.dataNascimento());
        fornecedor.setEmail(request.email().trim());
        fornecedor.setCep(Documentos.somenteDigitos(request.cep()));
        return fornecedor;
    }

    public static void aplicarAtualizacao(Fornecedor fornecedor, FornecedorUpdateRequest request) {
        fornecedor.setNome(request.nome().trim());
        fornecedor.setRg(textoOuNulo(request.rg()));
        fornecedor.setDataNascimento(request.dataNascimento());
        fornecedor.setEmail(request.email().trim());
        fornecedor.setCep(Documentos.somenteDigitos(request.cep()));
    }

    public static FornecedorResponse toResponse(Fornecedor fornecedor) {
        return new FornecedorResponse(
                fornecedor.getId(),
                fornecedor.getNome(),
                fornecedor.getCpfCnpj(),
                fornecedor.getRg(),
                fornecedor.getDataNascimento(),
                fornecedor.getEmail(),
                fornecedor.getCep(),
                fornecedor.getEmpresas().stream()
                        .sorted(Comparator.comparing(e -> e.getId()))
                        .map(e -> new EmpresaResumo(e.getId(), e.getNomeFantasia(), e.getCnpj()))
                        .toList());
    }

    public static FornecedorResumo toResumo(Fornecedor fornecedor) {
        return new FornecedorResumo(fornecedor.getId(), fornecedor.getNome(), fornecedor.getCpfCnpj());
    }

    private static String textoOuNulo(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }
}

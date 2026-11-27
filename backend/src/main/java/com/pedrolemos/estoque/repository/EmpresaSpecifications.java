package com.pedrolemos.estoque.repository;

import com.pedrolemos.estoque.model.Empresa;
import com.pedrolemos.estoque.validation.Documentos;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;

public final class EmpresaSpecifications {

    private EmpresaSpecifications() {}

    public static Specification<Empresa> filtrar(String nome, String cnpj) {
        List<Specification<Empresa>> filtros = new ArrayList<>();

        if (nome != null && !nome.isBlank()) {
            String padrao = FornecedorSpecifications.contem(nome);
            filtros.add((root, query, cb) ->
                    cb.like(cb.lower(root.get("nomeFantasia")), padrao, '\\'));
        }

        String digitos = Documentos.somenteDigitos(cnpj);
        if (digitos != null && !digitos.isEmpty()) {
            filtros.add((root, query, cb) ->
                    cb.like(root.get("cnpj"), digitos + "%"));
        }

        return Specification.allOf(filtros);
    }
}

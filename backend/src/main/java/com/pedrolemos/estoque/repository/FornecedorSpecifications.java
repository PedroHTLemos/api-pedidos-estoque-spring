package com.pedrolemos.estoque.repository;

import com.pedrolemos.estoque.model.Fornecedor;
import com.pedrolemos.estoque.validation.Documentos;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

public final class FornecedorSpecifications {

    private FornecedorSpecifications() {}

    public static Specification<Fornecedor> filtrar(String nome, String cpfCnpj) {
        List<Specification<Fornecedor>> filtros = new ArrayList<>();

        if (nome != null && !nome.isBlank()) {
            String padrao = contem(nome);
            filtros.add((root, query, cb) ->
                    cb.like(cb.lower(root.get("nome")), padrao, '\\'));
        }

        String digitos = Documentos.somenteDigitos(cpfCnpj);
        if (digitos != null && !digitos.isEmpty()) {
            filtros.add((root, query, cb) ->
                    cb.like(root.get("cpfCnpj"), digitos + "%"));
        }

        return Specification.allOf(filtros);
    }

    static String contem(String termo) {
        String escapado = termo.toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
        return "%" + escapado + "%";
    }
}

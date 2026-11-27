package com.pedrolemos.estoque.repository;

import com.pedrolemos.estoque.model.Produto;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

public final class ProdutoSpecifications {

    private ProdutoSpecifications() {}

    public static Specification<Produto> filtrar(String nome, String sku, Long fornecedorId, Boolean ativo) {
        List<Specification<Produto>> filtros = new ArrayList<>();

        if (nome != null && !nome.isBlank()) {
            String padrao = FornecedorSpecifications.contem(nome);
            filtros.add((root, query, cb) -> cb.like(cb.lower(root.<String>get("nome")), padrao, '\\'));
        }
        if (sku != null && !sku.isBlank()) {
            String prefixo = sku.trim().toUpperCase(Locale.ROOT) + "%";
            filtros.add((root, query, cb) -> cb.like(cb.upper(root.<String>get("sku")), prefixo));
        }
        if (fornecedorId != null) {
            filtros.add((root, query, cb) -> cb.equal(root.get("fornecedor").get("id"), fornecedorId));
        }
        if (ativo != null) {
            filtros.add((root, query, cb) -> cb.equal(root.get("ativo"), ativo));
        }

        return Specification.allOf(filtros);
    }
}

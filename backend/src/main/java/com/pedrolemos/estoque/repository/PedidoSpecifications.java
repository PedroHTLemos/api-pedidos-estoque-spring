package com.pedrolemos.estoque.repository;

import com.pedrolemos.estoque.model.Pedido;
import com.pedrolemos.estoque.model.StatusPedido;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;

public final class PedidoSpecifications {

    private PedidoSpecifications() {}

    public static Specification<Pedido> filtrar(Long empresaId, StatusPedido status) {
        List<Specification<Pedido>> filtros = new ArrayList<>();

        if (empresaId != null) {
            filtros.add((root, query, cb) -> cb.equal(root.get("empresa").get("id"), empresaId));
        }
        if (status != null) {
            filtros.add((root, query, cb) -> cb.equal(root.get("status"), status));
        }

        return Specification.allOf(filtros);
    }
}

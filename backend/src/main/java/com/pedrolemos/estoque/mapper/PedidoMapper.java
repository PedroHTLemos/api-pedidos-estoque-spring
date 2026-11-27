package com.pedrolemos.estoque.mapper;

import com.pedrolemos.estoque.dto.pedido.EmpresaResumoPedido;
import com.pedrolemos.estoque.dto.pedido.ItemPedidoResponse;
import com.pedrolemos.estoque.dto.pedido.PedidoResponse;
import com.pedrolemos.estoque.model.ItemPedido;
import com.pedrolemos.estoque.model.Pedido;
import java.util.Comparator;

public final class PedidoMapper {

    private PedidoMapper() {}

    public static PedidoResponse toResponse(Pedido pedido) {
        return new PedidoResponse(
                pedido.getId(),
                new EmpresaResumoPedido(pedido.getEmpresa().getId(), pedido.getEmpresa().getNomeFantasia()),
                pedido.getStatus(),
                pedido.getTotal(),
                pedido.getCriadoPor(),
                pedido.getCriadoEm(),
                pedido.getCanceladoEm(),
                pedido.getItens().stream()
                        .sorted(Comparator.comparing((ItemPedido i) -> i.getProduto().getId()))
                        .map(PedidoMapper::toItemResponse)
                        .toList());
    }

    private static ItemPedidoResponse toItemResponse(ItemPedido item) {
        return new ItemPedidoResponse(
                item.getProduto().getId(),
                item.getProduto().getSku(),
                item.getProduto().getNome(),
                item.getPrecoUnitario(),
                item.getQuantidade(),
                item.getSubtotal());
    }
}

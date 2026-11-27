export type StatusPedido = 'CONFIRMADO' | 'CANCELADO';

export interface EmpresaResumoPedido {
  id: number;
  nomeFantasia: string;
}

export interface ItemPedido {
  produtoId: number;
  sku: string;
  nome: string;
  precoUnitario: number;
  quantidade: number;
  subtotal: number;
}

export interface Pedido {
  id: number;
  empresa: EmpresaResumoPedido;
  status: StatusPedido;
  total: number;
  criadoPor: string;
  criadoEm: string;
  canceladoEm: string | null;
  itens: ItemPedido[];
}

export interface ItemPedidoRequest {
  produtoId: number;
  quantidade: number;
}

export interface PedidoRequest {
  empresaId: number;
  itens: ItemPedidoRequest[];
}

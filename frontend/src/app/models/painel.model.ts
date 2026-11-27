import { StatusPedido } from './pedido.model';

export interface PainelFornecedores {
  total: number;
  pessoasFisicas: number;
}

export interface PainelProdutos {
  ativos: number;
  semEstoque: number;
}

export interface PainelPedidosNoMes {
  quantidade: number;
  faturado: number;
}

export interface ProdutoEstoqueCritico {
  id: number;
  sku: string;
  nome: string;
  fornecedor: string;
  estoque: number;
}

export interface PedidoRecente {
  id: number;
  empresa: string;
  quantidadeItens: number;
  total: number;
  status: StatusPedido;
  criadoEm: string;
}

export interface PainelResponse {
  empresas: number;
  fornecedores: PainelFornecedores;
  produtos: PainelProdutos;
  pedidosNoMes: PainelPedidosNoMes;
  estoqueCritico: ProdutoEstoqueCritico[];
  pedidosRecentes: PedidoRecente[];
}

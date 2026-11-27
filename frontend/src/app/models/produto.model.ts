import { FornecedorResumo } from './fornecedor.model';

export interface Produto {
  id: number;
  sku: string;
  nome: string;
  preco: number;
  estoque: number;
  ativo: boolean;
  fornecedor: FornecedorResumo;
  criadoEm: string;
}

export interface ProdutoRequest {
  sku: string;
  nome: string;
  preco: number;
  fornecedorId: number;
}

export interface ProdutoUpdateRequest {
  nome: string;
  preco: number;
  ativo: boolean;
}

import { FornecedorResumo } from './fornecedor.model';

export interface EmpresaResumo {
  id: number;
  nomeFantasia: string;
  cnpj: string;
  uf: string | null;
}

export interface Empresa {
  id: number;
  cnpj: string;
  nomeFantasia: string;
  cep: string;
  uf: string | null;
  fornecedores: FornecedorResumo[];
}

export interface EmpresaRequest {
  cnpj: string;
  nomeFantasia: string;
  cep: string;
  fornecedorIds: number[];
}

export interface EmpresaUpdateRequest {
  nomeFantasia: string;
  cep: string;
  fornecedorIds: number[];
}

import { FornecedorResumo } from './fornecedor.model';

export interface EmpresaResumo {
  id: number;
  nomeFantasia: string;
  cnpj: string;
}

export interface Empresa {
  id: number;
  cnpj: string;
  nomeFantasia: string;
  cep: string;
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

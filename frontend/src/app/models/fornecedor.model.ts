import { EmpresaResumo } from './empresa.model';

export interface FornecedorResumo {
  id: number;
  nome: string;
  cpfCnpj: string;
}

export interface Fornecedor {
  id: number;
  nome: string;
  cpfCnpj: string;
  rg: string | null;
  dataNascimento: string | null;
  email: string;
  cep: string;
  empresas: EmpresaResumo[];
}

export interface FornecedorRequest {
  nome: string;
  cpfCnpj: string;
  rg: string | null;
  dataNascimento: string | null;
  email: string;
  cep: string;
}

export interface FornecedorUpdateRequest {
  nome: string;
  rg: string | null;
  dataNascimento: string | null;
  email: string;
  cep: string;
}

import { Component, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { CommonModule } from '@angular/common';
import { EmpresaService } from '../../services/empresa.service';
import { FornecedorService } from '../../services/fornecedor.service';
import { Empresa } from '../../models/empresa.model';
import { Fornecedor } from '../../models/fornecedor.model';
import { mensagemDeErro } from '../../models/problem-detail.model';

interface EmpresaForm {
  cnpj: string;
  nomeFantasia: string;
  cep: string;
  fornecedorIds: number[];
}

function formularioVazio(): EmpresaForm {
  return { cnpj: '', nomeFantasia: '', cep: '', fornecedorIds: [] };
}

@Component({
  selector: 'app-empresa',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './empresa.component.html',
  styleUrls: ['./empresa.component.css']
})
export class EmpresaComponent implements OnInit {

  empresas: Empresa[] = [];
  fornecedores: Fornecedor[] = [];
  dropdownAberto = false;

  empresaForm: EmpresaForm = formularioVazio();
  empresaEditandoId: number | null = null;
  erro = '';

  constructor(private empresaService: EmpresaService, private fornecedorService: FornecedorService) {}

  get editando(): boolean {
    return this.empresaEditandoId !== null;
  }

  ngOnInit(): void {
    this.listarEmpresas();
    this.listarFornecedores();
  }

  listarEmpresas(): void {
    this.empresaService.listar().subscribe(res => this.empresas = res || []);
  }

  listarFornecedores(): void {
    this.fornecedorService.listar().subscribe(res => this.fornecedores = res || []);
  }

  isFornecedorSelecionado(id: number): boolean {
    return this.empresaForm.fornecedorIds.includes(id);
  }

  toggleFornecedor(id: number): void {
    const ids = this.empresaForm.fornecedorIds;
    const idx = ids.indexOf(id);
    if (idx > -1) {
      ids.splice(idx, 1);
    } else {
      ids.push(id);
    }
  }

  salvarEmpresa(): void {
    this.erro = '';
    const { cnpj, nomeFantasia, cep, fornecedorIds } = this.empresaForm;

    const operacao = this.empresaEditandoId !== null
      ? this.empresaService.atualizar(this.empresaEditandoId, { nomeFantasia, cep, fornecedorIds })
      : this.empresaService.criar({ cnpj, nomeFantasia, cep, fornecedorIds });

    operacao.subscribe({
      next: () => {
        this.resetForm();
        this.listarEmpresas();
      },
      error: (err: unknown) => {
        this.erro = mensagemDeErro(err, 'Não foi possível salvar a empresa.');
      }
    });
  }

  editarEmpresa(empresa: Empresa): void {
    this.erro = '';
    this.empresaForm = {
      cnpj: empresa.cnpj,
      nomeFantasia: empresa.nomeFantasia,
      cep: empresa.cep,
      fornecedorIds: empresa.fornecedores.map(f => f.id)
    };
    this.empresaEditandoId = empresa.id;
    this.dropdownAberto = false;
  }

  excluirEmpresa(id: number): void {
    if (!confirm('Deseja realmente excluir?')) return;

    this.erro = '';
    this.empresaService.excluir(id).subscribe({
      next: () => this.listarEmpresas(),
      error: (err: unknown) => {
        this.erro = mensagemDeErro(err, 'Não foi possível excluir a empresa.');
      }
    });
  }

  resetForm(): void {
    this.empresaForm = formularioVazio();
    this.empresaEditandoId = null;
    this.dropdownAberto = false;
    this.erro = '';
  }

  fornecedoresSelecionados(empresa: Empresa): number {
    return empresa.fornecedores.length;
  }
}

import { Component, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { CommonModule } from '@angular/common';
import { EmpresaService } from '../../services/empresa.service';
import { FornecedorService } from '../../services/fornecedor.service';
import { CepService } from '../../services/cep.service';
import { Empresa } from '../../models/empresa.model';
import { Fornecedor } from '../../models/fornecedor.model';
import { mensagemDeErro } from '../../models/problem-detail.model';
import { CepPipe } from '../../pipes/cep.pipe';
import { DocumentoPipe } from '../../pipes/documento.pipe';

interface EmpresaForm {
  cnpj: string;
  nomeFantasia: string;
  cep: string;
  fornecedorIds: number[];
}

const TAMANHO_PAGINA = 20;

function formularioVazio(): EmpresaForm {
  return { cnpj: '', nomeFantasia: '', cep: '', fornecedorIds: [] };
}

@Component({
  selector: 'app-empresa',
  standalone: true,
  imports: [CommonModule, FormsModule, DocumentoPipe, CepPipe],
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
  cepInfo = '';
  cepErro = '';

  filtroNome = '';
  filtroCnpj = '';
  pagina = 0;
  totalPaginas = 0;
  totalElementos = 0;
  carregando = false;

  constructor(
    private empresaService: EmpresaService,
    private fornecedorService: FornecedorService,
    private cepService: CepService
  ) {}

  get editando(): boolean {
    return this.empresaEditandoId !== null;
  }

  ngOnInit(): void {
    this.carregarEmpresas();
    this.carregarFornecedores();
  }

  carregarEmpresas(): void {
    this.carregando = true;
    this.empresaService.listar(
      { nome: this.filtroNome, cnpj: this.filtroCnpj },
      { page: this.pagina, size: TAMANHO_PAGINA, sort: 'nomeFantasia,asc' }
    ).subscribe({
      next: res => {
        this.empresas = res.conteudo;
        this.pagina = res.pagina;
        this.totalPaginas = res.totalPaginas;
        this.totalElementos = res.totalElementos;
        this.carregando = false;
      },
      error: (err: unknown) => {
        this.carregando = false;
        this.erro = mensagemDeErro(err, 'Não foi possível carregar as empresas.');
      }
    });
  }

  carregarFornecedores(): void {
    this.fornecedorService.listarTodos().subscribe(res => this.fornecedores = res);
  }

  aplicarFiltro(): void {
    this.pagina = 0;
    this.carregarEmpresas();
  }

  limparFiltro(): void {
    this.filtroNome = '';
    this.filtroCnpj = '';
    this.pagina = 0;
    this.carregarEmpresas();
  }

  paginaAnterior(): void {
    if (this.pagina > 0) {
      this.pagina--;
      this.carregarEmpresas();
    }
  }

  proximaPagina(): void {
    if (this.pagina < this.totalPaginas - 1) {
      this.pagina++;
      this.carregarEmpresas();
    }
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
        this.carregarEmpresas();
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
    this.cepInfo = '';
    this.cepErro = '';
  }

  excluirEmpresa(id: number): void {
    if (!confirm('Deseja realmente excluir?')) return;

    this.erro = '';
    this.empresaService.excluir(id).subscribe({
      next: () => {
        if (this.empresas.length === 1 && this.pagina > 0) {
          this.pagina--;
        }
        this.carregarEmpresas();
      },
      error: (err: unknown) => {
        this.erro = mensagemDeErro(err, 'Não foi possível excluir a empresa.');
      }
    });
  }

  validarCep(): void {
    this.cepInfo = '';
    this.cepErro = '';
    if (!this.empresaForm.cep.trim()) return;

    this.cepService.consultar(this.empresaForm.cep).subscribe({
      next: local => this.cepInfo = `${local.cidade}/${local.uf}`,
      error: (err: unknown) => {
        this.cepErro = err instanceof Error ? err.message : 'Não foi possível validar o CEP agora.';
      }
    });
  }

  resetForm(): void {
    this.empresaForm = formularioVazio();
    this.empresaEditandoId = null;
    this.dropdownAberto = false;
    this.erro = '';
    this.cepInfo = '';
    this.cepErro = '';
  }

  fornecedoresSelecionados(empresa: Empresa): number {
    return empresa.fornecedores.length;
  }
}

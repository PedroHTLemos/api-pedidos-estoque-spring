import { Component, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { CommonModule } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { FornecedorService } from '../../services/fornecedor.service';
import { Fornecedor, FornecedorRequest, FornecedorUpdateRequest } from '../../models/fornecedor.model';
import { mensagemDeErro } from '../../models/problem-detail.model';

interface FornecedorForm {
  nome: string;
  cpfCnpj: string;
  rg: string;
  dataNascimento: string;
  email: string;
  cep: string;
}

const TAMANHO_PAGINA = 20;

function formularioVazio(): FornecedorForm {
  return { nome: '', cpfCnpj: '', rg: '', dataNascimento: '', email: '', cep: '' };
}

function vazioParaNulo(valor: string): string | null {
  return valor.trim() === '' ? null : valor.trim();
}

@Component({
  selector: 'app-fornecedor',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './fornecedor.component.html',
  styleUrls: ['./fornecedor.component.css']
})
export class FornecedorComponent implements OnInit {

  fornecedores: Fornecedor[] = [];

  filtroNome = '';
  filtroCpfCnpj = '';
  pagina = 0;
  totalPaginas = 0;
  totalElementos = 0;
  carregando = false;

  fornecedorForm: FornecedorForm = formularioVazio();
  fornecedorEditandoId: number | null = null;
  erro = '';

  constructor(
    private fornecedorService: FornecedorService,
    private http: HttpClient
  ) {}

  get editando(): boolean {
    return this.fornecedorEditandoId !== null;
  }

  ngOnInit(): void {
    this.carregarFornecedores();
  }

  carregarFornecedores(): void {
    this.carregando = true;
    this.fornecedorService.listar(
      { nome: this.filtroNome, cpfCnpj: this.filtroCpfCnpj },
      { page: this.pagina, size: TAMANHO_PAGINA, sort: 'nome,asc' }
    ).subscribe({
      next: res => {
        this.fornecedores = res.conteudo;
        this.pagina = res.pagina;
        this.totalPaginas = res.totalPaginas;
        this.totalElementos = res.totalElementos;
        this.carregando = false;
      },
      error: (err: unknown) => {
        this.carregando = false;
        this.erro = mensagemDeErro(err, 'Não foi possível carregar os fornecedores.');
      }
    });
  }

  aplicarFiltro(): void {
    this.pagina = 0;
    this.carregarFornecedores();
  }

  limparFiltro(): void {
    this.filtroNome = '';
    this.filtroCpfCnpj = '';
    this.pagina = 0;
    this.carregarFornecedores();
  }

  paginaAnterior(): void {
    if (this.pagina > 0) {
      this.pagina--;
      this.carregarFornecedores();
    }
  }

  proximaPagina(): void {
    if (this.pagina < this.totalPaginas - 1) {
      this.pagina++;
      this.carregarFornecedores();
    }
  }

  salvarFornecedor(): void {
    this.erro = '';
    const f = this.fornecedorForm;

    const operacao = this.fornecedorEditandoId !== null
      ? this.fornecedorService.atualizar(this.fornecedorEditandoId, this.paraAtualizacao(f))
      : this.fornecedorService.criar(this.paraCriacao(f));

    operacao.subscribe({
      next: () => {
        this.resetForm();
        this.carregarFornecedores();
      },
      error: (err: unknown) => {
        this.erro = mensagemDeErro(err, 'Não foi possível salvar o fornecedor.');
      }
    });
  }

  editarFornecedor(fornecedor: Fornecedor): void {
    this.erro = '';
    this.fornecedorForm = {
      nome: fornecedor.nome,
      cpfCnpj: fornecedor.cpfCnpj,
      rg: fornecedor.rg ?? '',
      dataNascimento: fornecedor.dataNascimento ?? '',
      email: fornecedor.email,
      cep: fornecedor.cep
    };
    this.fornecedorEditandoId = fornecedor.id;
  }

  excluirFornecedor(id: number): void {
    if (!confirm('Deseja realmente excluir este fornecedor?')) return;

    this.erro = '';
    this.fornecedorService.deletar(id).subscribe({
      next: () => {
        if (this.fornecedores.length === 1 && this.pagina > 0) {
          this.pagina--;
        }
        this.carregarFornecedores();
      },
      error: (err: unknown) => {
        this.erro = mensagemDeErro(err, 'Não foi possível excluir o fornecedor.');
      }
    });
  }

  validarCep(): void {
    const cep = this.fornecedorForm.cep?.replace(/\D/g, '');

    if (!cep || cep.length !== 8) {
      alert('CEP inválido.');
      return;
    }

    this.http.get<{ erro?: boolean }>(`https://viacep.com.br/ws/${cep}/json/`)
      .subscribe({
        next: res => {
          if (res.erro) {
            alert('CEP não encontrado.');
          }
        },
        error: () => alert('Erro ao validar CEP.')
      });
  }

  resetForm(): void {
    this.fornecedorForm = formularioVazio();
    this.fornecedorEditandoId = null;
    this.erro = '';
  }

  private paraCriacao(f: FornecedorForm): FornecedorRequest {
    return {
      nome: f.nome,
      cpfCnpj: f.cpfCnpj,
      rg: vazioParaNulo(f.rg),
      dataNascimento: vazioParaNulo(f.dataNascimento),
      email: f.email,
      cep: f.cep
    };
  }

  private paraAtualizacao(f: FornecedorForm): FornecedorUpdateRequest {
    return {
      nome: f.nome,
      rg: vazioParaNulo(f.rg),
      dataNascimento: vazioParaNulo(f.dataNascimento),
      email: f.email,
      cep: f.cep
    };
  }
}

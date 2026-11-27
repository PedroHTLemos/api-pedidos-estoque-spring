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
  fornecedoresFiltrados: Fornecedor[] = [];

  filtroNome = '';
  filtroCpfCnpj = '';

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
    this.listarFornecedores();
  }

  listarFornecedores(): void {
    this.fornecedorService.listar().subscribe(res => {
      this.fornecedores = res || [];
      this.fornecedoresFiltrados = [...this.fornecedores];
    });
  }

  aplicarFiltro(): void {
    this.fornecedoresFiltrados = this.fornecedores.filter(f =>
      (!this.filtroNome ||
        f.nome.toLowerCase().includes(this.filtroNome.toLowerCase())) &&
      (!this.filtroCpfCnpj ||
        f.cpfCnpj.includes(this.filtroCpfCnpj.replace(/\D/g, '')))
    );
  }

  limparFiltro(): void {
    this.filtroNome = '';
    this.filtroCpfCnpj = '';
    this.fornecedoresFiltrados = [...this.fornecedores];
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
        this.listarFornecedores();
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
      next: () => this.listarFornecedores(),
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

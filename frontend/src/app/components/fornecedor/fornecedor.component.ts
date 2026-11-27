import { Component, OnInit, computed, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { CommonModule } from '@angular/common';
import { FornecedorService } from '../../services/fornecedor.service';
import { CepService } from '../../services/cep.service';
import { Fornecedor, FornecedorRequest, FornecedorUpdateRequest } from '../../models/fornecedor.model';
import { mensagemDeErro } from '../../models/problem-detail.model';
import { CepPipe } from '../../pipes/cep.pipe';
import { DocumentoPipe } from '../../pipes/documento.pipe';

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
  imports: [CommonModule, FormsModule, DocumentoPipe, CepPipe],
  templateUrl: './fornecedor.component.html',
  styleUrls: ['./fornecedor.component.css']
})
export class FornecedorComponent implements OnInit {

  readonly fornecedores = signal<Fornecedor[]>([]);

  filtroNome = '';
  filtroCpfCnpj = '';
  readonly pagina = signal(0);
  readonly totalPaginas = signal(0);
  readonly totalElementos = signal(0);
  readonly carregando = signal(false);

  readonly fornecedorForm = signal<FornecedorForm>(formularioVazio());
  readonly fornecedorEditandoId = signal<number | null>(null);
  readonly editando = computed(() => this.fornecedorEditandoId() !== null);
  readonly erro = signal('');

  readonly cepInfo = signal('');
  readonly cepErro = signal('');

  constructor(
    private fornecedorService: FornecedorService,
    private cepService: CepService
  ) {}

  ngOnInit(): void {
    this.carregarFornecedores();
  }

  carregarFornecedores(): void {
    this.carregando.set(true);
    this.fornecedorService.listar(
      { nome: this.filtroNome, cpfCnpj: this.filtroCpfCnpj },
      { page: this.pagina(), size: TAMANHO_PAGINA, sort: 'nome,asc' }
    ).subscribe({
      next: res => {
        this.fornecedores.set(res.conteudo);
        this.pagina.set(res.pagina);
        this.totalPaginas.set(res.totalPaginas);
        this.totalElementos.set(res.totalElementos);
        this.carregando.set(false);
      },
      error: (err: unknown) => {
        this.carregando.set(false);
        this.erro.set(mensagemDeErro(err, 'Não foi possível carregar os fornecedores.'));
      }
    });
  }

  aplicarFiltro(): void {
    this.pagina.set(0);
    this.carregarFornecedores();
  }

  limparFiltro(): void {
    this.filtroNome = '';
    this.filtroCpfCnpj = '';
    this.pagina.set(0);
    this.carregarFornecedores();
  }

  paginaAnterior(): void {
    if (this.pagina() > 0) {
      this.pagina.update(p => p - 1);
      this.carregarFornecedores();
    }
  }

  proximaPagina(): void {
    if (this.pagina() < this.totalPaginas() - 1) {
      this.pagina.update(p => p + 1);
      this.carregarFornecedores();
    }
  }

  atualizarCampo<K extends keyof FornecedorForm>(campo: K, valor: FornecedorForm[K]): void {
    this.fornecedorForm.update(f => ({ ...f, [campo]: valor }));
  }

  salvarFornecedor(): void {
    this.erro.set('');
    const f = this.fornecedorForm();
    const id = this.fornecedorEditandoId();

    const operacao = id !== null
      ? this.fornecedorService.atualizar(id, this.paraAtualizacao(f))
      : this.fornecedorService.criar(this.paraCriacao(f));

    operacao.subscribe({
      next: () => {
        this.resetForm();
        this.carregarFornecedores();
      },
      error: (err: unknown) => {
        this.erro.set(mensagemDeErro(err, 'Não foi possível salvar o fornecedor.'));
      }
    });
  }

  editarFornecedor(fornecedor: Fornecedor): void {
    this.erro.set('');
    this.fornecedorForm.set({
      nome: fornecedor.nome,
      cpfCnpj: fornecedor.cpfCnpj,
      rg: fornecedor.rg ?? '',
      dataNascimento: fornecedor.dataNascimento ?? '',
      email: fornecedor.email,
      cep: fornecedor.cep
    });
    this.fornecedorEditandoId.set(fornecedor.id);
    this.cepInfo.set('');
    this.cepErro.set('');
  }

  excluirFornecedor(id: number): void {
    if (!confirm('Deseja realmente excluir este fornecedor?')) return;

    this.erro.set('');
    this.fornecedorService.deletar(id).subscribe({
      next: () => {
        if (this.fornecedores().length === 1 && this.pagina() > 0) {
          this.pagina.update(p => p - 1);
        }
        this.carregarFornecedores();
      },
      error: (err: unknown) => {
        this.erro.set(mensagemDeErro(err, 'Não foi possível excluir o fornecedor.'));
      }
    });
  }

  validarCep(): void {
    this.cepInfo.set('');
    this.cepErro.set('');
    const cep = this.fornecedorForm().cep;
    if (!cep.trim()) return;

    this.cepService.consultar(cep).subscribe({
      next: local => this.cepInfo.set(`${local.cidade}/${local.uf}`),
      error: (err: unknown) => {
        this.cepErro.set(err instanceof Error ? err.message : 'Não foi possível validar o CEP agora.');
      }
    });
  }

  resetForm(): void {
    this.fornecedorForm.set(formularioVazio());
    this.fornecedorEditandoId.set(null);
    this.erro.set('');
    this.cepInfo.set('');
    this.cepErro.set('');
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

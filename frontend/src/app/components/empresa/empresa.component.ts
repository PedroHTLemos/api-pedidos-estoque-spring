import { Component, OnInit, computed, signal } from '@angular/core';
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

  readonly empresas = signal<Empresa[]>([]);
  readonly fornecedores = signal<Fornecedor[]>([]);
  readonly dropdownAberto = signal(false);

  readonly empresaForm = signal<EmpresaForm>(formularioVazio());
  readonly empresaEditandoId = signal<number | null>(null);
  readonly editando = computed(() => this.empresaEditandoId() !== null);
  readonly erro = signal('');
  readonly cepInfo = signal('');
  readonly cepErro = signal('');

  filtroNome = '';
  filtroCnpj = '';
  readonly pagina = signal(0);
  readonly totalPaginas = signal(0);
  readonly totalElementos = signal(0);
  readonly carregando = signal(false);

  constructor(
    private empresaService: EmpresaService,
    private fornecedorService: FornecedorService,
    private cepService: CepService
  ) {}

  ngOnInit(): void {
    this.carregarEmpresas();
    this.carregarFornecedores();
  }

  carregarEmpresas(): void {
    this.carregando.set(true);
    this.empresaService.listar(
      { nome: this.filtroNome, cnpj: this.filtroCnpj },
      { page: this.pagina(), size: TAMANHO_PAGINA, sort: 'nomeFantasia,asc' }
    ).subscribe({
      next: res => {
        this.empresas.set(res.conteudo);
        this.pagina.set(res.pagina);
        this.totalPaginas.set(res.totalPaginas);
        this.totalElementos.set(res.totalElementos);
        this.carregando.set(false);
      },
      error: (err: unknown) => {
        this.carregando.set(false);
        this.erro.set(mensagemDeErro(err, 'Não foi possível carregar as empresas.'));
      }
    });
  }

  carregarFornecedores(): void {
    this.fornecedorService.listarTodos().subscribe(res => this.fornecedores.set(res));
  }

  aplicarFiltro(): void {
    this.pagina.set(0);
    this.carregarEmpresas();
  }

  limparFiltro(): void {
    this.filtroNome = '';
    this.filtroCnpj = '';
    this.pagina.set(0);
    this.carregarEmpresas();
  }

  paginaAnterior(): void {
    if (this.pagina() > 0) {
      this.pagina.update(p => p - 1);
      this.carregarEmpresas();
    }
  }

  proximaPagina(): void {
    if (this.pagina() < this.totalPaginas() - 1) {
      this.pagina.update(p => p + 1);
      this.carregarEmpresas();
    }
  }

  atualizarCampo<K extends keyof EmpresaForm>(campo: K, valor: EmpresaForm[K]): void {
    this.empresaForm.update(f => ({ ...f, [campo]: valor }));
  }

  toggleDropdown(): void {
    this.dropdownAberto.update(aberto => !aberto);
  }

  isFornecedorSelecionado(id: number): boolean {
    return this.empresaForm().fornecedorIds.includes(id);
  }

  toggleFornecedor(id: number): void {
    this.empresaForm.update(f => ({
      ...f,
      fornecedorIds: f.fornecedorIds.includes(id)
        ? f.fornecedorIds.filter(x => x !== id)
        : [...f.fornecedorIds, id]
    }));
  }

  salvarEmpresa(): void {
    this.erro.set('');
    const { cnpj, nomeFantasia, cep, fornecedorIds } = this.empresaForm();
    const id = this.empresaEditandoId();

    const operacao = id !== null
      ? this.empresaService.atualizar(id, { nomeFantasia, cep, fornecedorIds })
      : this.empresaService.criar({ cnpj, nomeFantasia, cep, fornecedorIds });

    operacao.subscribe({
      next: () => {
        this.resetForm();
        this.carregarEmpresas();
      },
      error: (err: unknown) => {
        this.erro.set(mensagemDeErro(err, 'Não foi possível salvar a empresa.'));
      }
    });
  }

  editarEmpresa(empresa: Empresa): void {
    this.erro.set('');
    this.empresaForm.set({
      cnpj: empresa.cnpj,
      nomeFantasia: empresa.nomeFantasia,
      cep: empresa.cep,
      fornecedorIds: empresa.fornecedores.map(f => f.id)
    });
    this.empresaEditandoId.set(empresa.id);
    this.dropdownAberto.set(false);
    this.cepInfo.set('');
    this.cepErro.set('');
  }

  excluirEmpresa(id: number): void {
    if (!confirm('Deseja realmente excluir?')) return;

    this.erro.set('');
    this.empresaService.excluir(id).subscribe({
      next: () => {
        if (this.empresas().length === 1 && this.pagina() > 0) {
          this.pagina.update(p => p - 1);
        }
        this.carregarEmpresas();
      },
      error: (err: unknown) => {
        this.erro.set(mensagemDeErro(err, 'Não foi possível excluir a empresa.'));
      }
    });
  }

  validarCep(): void {
    this.cepInfo.set('');
    this.cepErro.set('');
    const cep = this.empresaForm().cep;
    if (!cep.trim()) return;

    this.cepService.consultar(cep).subscribe({
      next: local => this.cepInfo.set(`${local.cidade}/${local.uf}`),
      error: (err: unknown) => {
        this.cepErro.set(err instanceof Error ? err.message : 'Não foi possível validar o CEP agora.');
      }
    });
  }

  resetForm(): void {
    this.empresaForm.set(formularioVazio());
    this.empresaEditandoId.set(null);
    this.dropdownAberto.set(false);
    this.erro.set('');
    this.cepInfo.set('');
    this.cepErro.set('');
  }

  fornecedoresSelecionados(empresa: Empresa): number {
    return empresa.fornecedores.length;
  }
}

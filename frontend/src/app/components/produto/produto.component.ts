import { Component, OnInit, computed, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { CommonModule } from '@angular/common';
import { FornecedorService } from '../../services/fornecedor.service';
import { FiltroProduto, ProdutoService } from '../../services/produto.service';
import { Fornecedor } from '../../models/fornecedor.model';
import { Produto } from '../../models/produto.model';
import { Movimentacao, ROTULO_TIPO_MOVIMENTACAO } from '../../models/movimentacao.model';
import { mensagemDeErro } from '../../models/problem-detail.model';
import { DocumentoPipe } from '../../pipes/documento.pipe';
import { ConfirmacaoService } from '../../shared/confirmacao/confirmacao.service';
import { filter, switchMap } from 'rxjs';

interface ProdutoForm {
  sku: string;
  nome: string;
  preco: number | null;
  fornecedorId: number | null;
  ativo: boolean;
}

type Situacao = 'todos' | 'ativos' | 'inativos';

const TAMANHO_PAGINA = 20;
const TAMANHO_MOVIMENTACOES = 10;

function formularioVazio(): ProdutoForm {
  return { sku: '', nome: '', preco: null, fornecedorId: null, ativo: true };
}

@Component({
  selector: 'app-produto',
  standalone: true,
  imports: [CommonModule, FormsModule, DocumentoPipe],
  templateUrl: './produto.component.html',
  styleUrls: ['./produto.component.css']
})
export class ProdutoComponent implements OnInit {

  readonly produtos = signal<Produto[]>([]);
  readonly fornecedores = signal<Fornecedor[]>([]);
  readonly rotulosTipo = ROTULO_TIPO_MOVIMENTACAO;

  readonly produtoForm = signal<ProdutoForm>(formularioVazio());
  readonly produtoEditandoId = signal<number | null>(null);
  readonly editando = computed(() => this.produtoEditandoId() !== null);
  readonly erro = signal('');

  filtroNome = '';
  filtroSku = '';
  filtroFornecedorId: number | null = null;
  filtroSituacao: Situacao = 'todos';
  readonly pagina = signal(0);
  readonly totalPaginas = signal(0);
  readonly totalElementos = signal(0);
  readonly carregando = signal(false);
  readonly erroLista = signal('');

  readonly entradaProdutoId = signal<number | null>(null);
  entradaQuantidade: number | null = null;
  entradaObservacao = '';
  readonly entradaErro = signal('');
  readonly salvandoEntrada = signal(false);

  readonly movimentacoesProdutoId = signal<number | null>(null);
  readonly movimentacoes = signal<Movimentacao[]>([]);
  readonly movPagina = signal(0);
  readonly movTotalPaginas = signal(0);
  readonly carregandoMovimentacoes = signal(false);

  constructor(
    private produtoService: ProdutoService,
    private fornecedorService: FornecedorService,
    private confirmacao: ConfirmacaoService
  ) {}

  ngOnInit(): void {
    this.carregarProdutos();
    this.carregarFornecedores();
  }

  carregarFornecedores(): void {
    this.fornecedorService.listarTodos().subscribe(res => this.fornecedores.set(res));
  }

  carregarProdutos(): void {
    this.carregando.set(true);
    this.produtoService.listar(this.filtroAtual(), {
      page: this.pagina(),
      size: TAMANHO_PAGINA,
      sort: 'nome,asc'
    }).subscribe({
      next: res => {
        this.produtos.set(res.conteudo);
        this.pagina.set(res.pagina);
        this.totalPaginas.set(res.totalPaginas);
        this.totalElementos.set(res.totalElementos);
        this.carregando.set(false);
      },
      error: (err: unknown) => {
        this.carregando.set(false);
        this.erroLista.set(mensagemDeErro(err, 'Não foi possível carregar os produtos.'));
      }
    });
  }

  aplicarFiltro(): void {
    this.pagina.set(0);
    this.carregarProdutos();
  }

  limparFiltro(): void {
    this.filtroNome = '';
    this.filtroSku = '';
    this.filtroFornecedorId = null;
    this.filtroSituacao = 'todos';
    this.pagina.set(0);
    this.carregarProdutos();
  }

  paginaAnterior(): void {
    if (this.pagina() > 0) {
      this.pagina.update(p => p - 1);
      this.carregarProdutos();
    }
  }

  proximaPagina(): void {
    if (this.pagina() < this.totalPaginas() - 1) {
      this.pagina.update(p => p + 1);
      this.carregarProdutos();
    }
  }

  atualizarCampo<K extends keyof ProdutoForm>(campo: K, valor: ProdutoForm[K]): void {
    this.produtoForm.update(f => ({ ...f, [campo]: valor }));
  }

  salvarProduto(): void {
    this.erro.set('');
    const f = this.produtoForm();
    if (f.preco == null) return;

    const id = this.produtoEditandoId();
    const operacao = id !== null
      ? this.produtoService.atualizar(id, { nome: f.nome, preco: f.preco, ativo: f.ativo })
      : this.produtoService.criar({ sku: f.sku, nome: f.nome, preco: f.preco, fornecedorId: f.fornecedorId ?? 0 });

    operacao.subscribe({
      next: () => {
        this.resetForm();
        this.carregarProdutos();
      },
      error: (err: unknown) => {
        this.erro.set(mensagemDeErro(err, 'Não foi possível salvar o produto.'));
      }
    });
  }

  editarProduto(produto: Produto): void {
    this.erro.set('');
    this.produtoForm.set({
      sku: produto.sku,
      nome: produto.nome,
      preco: produto.preco,
      fornecedorId: produto.fornecedor.id,
      ativo: produto.ativo
    });
    this.produtoEditandoId.set(produto.id);
  }

  resetForm(): void {
    this.produtoForm.set(formularioVazio());
    this.produtoEditandoId.set(null);
    this.erro.set('');
  }

  desativarProduto(produto: Produto): void {
    this.erroLista.set('');
    this.confirmacao.confirmar({
      titulo: 'Desativar produto',
      mensagem: `Desativar o produto ${produto.sku}? Ele deixa de aparecer nos novos pedidos, mas o histórico é preservado.`,
      textoConfirmar: 'Desativar',
      perigo: true
    }).pipe(
      filter(confirmada => confirmada),
      switchMap(() => this.produtoService.desativar(produto.id))
    ).subscribe({
      next: () => {
        if (this.produtoEditandoId() === produto.id) {
          this.resetForm();
        }
        this.carregarProdutos();
      },
      error: (err: unknown) => {
        this.erroLista.set(mensagemDeErro(err, 'Não foi possível desativar o produto.'));
      }
    });
  }

  abrirEntrada(produto: Produto): void {
    this.entradaProdutoId.set(produto.id);
    this.entradaQuantidade = null;
    this.entradaObservacao = '';
    this.entradaErro.set('');
  }

  fecharEntrada(): void {
    this.entradaProdutoId.set(null);
    this.entradaErro.set('');
  }

  registrarEntrada(produto: Produto): void {
    if (this.entradaQuantidade == null || this.entradaQuantidade < 1) return;

    this.salvandoEntrada.set(true);
    this.entradaErro.set('');
    this.produtoService.registrarEntrada(produto.id, {
      quantidade: this.entradaQuantidade,
      observacao: this.entradaObservacao.trim() || null
    }).subscribe({
      next: movimentacao => {
        this.salvandoEntrada.set(false);
        this.produtos.update(lista => lista.map(p =>
          p.id === produto.id ? { ...p, estoque: movimentacao.saldoApos } : p));
        this.fecharEntrada();
        if (this.movimentacoesProdutoId() === produto.id) {
          this.carregarMovimentacoes();
        }
      },
      error: (err: unknown) => {
        this.salvandoEntrada.set(false);
        this.entradaErro.set(mensagemDeErro(err, 'Não foi possível registrar a entrada.'));
      }
    });
  }

  alternarMovimentacoes(produto: Produto): void {
    if (this.movimentacoesProdutoId() === produto.id) {
      this.movimentacoesProdutoId.set(null);
      this.movimentacoes.set([]);
      return;
    }
    this.movimentacoesProdutoId.set(produto.id);
    this.movPagina.set(0);
    this.carregarMovimentacoes();
  }

  carregarMovimentacoes(): void {
    const id = this.movimentacoesProdutoId();
    if (id === null) return;

    this.carregandoMovimentacoes.set(true);
    this.produtoService.listarMovimentacoes(id, {
      page: this.movPagina(),
      size: TAMANHO_MOVIMENTACOES
    }).subscribe({
      next: res => {
        this.movimentacoes.set(res.conteudo);
        this.movPagina.set(res.pagina);
        this.movTotalPaginas.set(res.totalPaginas);
        this.carregandoMovimentacoes.set(false);
      },
      error: (err: unknown) => {
        this.carregandoMovimentacoes.set(false);
        this.erroLista.set(mensagemDeErro(err, 'Não foi possível carregar as movimentações.'));
      }
    });
  }

  movAnterior(): void {
    if (this.movPagina() > 0) {
      this.movPagina.update(p => p - 1);
      this.carregarMovimentacoes();
    }
  }

  movProxima(): void {
    if (this.movPagina() < this.movTotalPaginas() - 1) {
      this.movPagina.update(p => p + 1);
      this.carregarMovimentacoes();
    }
  }

  private filtroAtual(): FiltroProduto {
    return {
      nome: this.filtroNome,
      sku: this.filtroSku,
      fornecedorId: this.filtroFornecedorId ?? undefined,
      ativo: this.filtroSituacao === 'todos' ? undefined : this.filtroSituacao === 'ativos'
    };
  }
}

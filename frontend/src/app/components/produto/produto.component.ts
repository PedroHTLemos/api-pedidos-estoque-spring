import { Component, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { CommonModule } from '@angular/common';
import { FornecedorService } from '../../services/fornecedor.service';
import { FiltroProduto, ProdutoService } from '../../services/produto.service';
import { Fornecedor } from '../../models/fornecedor.model';
import { Produto } from '../../models/produto.model';
import { Movimentacao, ROTULO_TIPO_MOVIMENTACAO } from '../../models/movimentacao.model';
import { mensagemDeErro } from '../../models/problem-detail.model';
import { DocumentoPipe } from '../../pipes/documento.pipe';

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

  produtos: Produto[] = [];
  fornecedores: Fornecedor[] = [];
  rotulosTipo = ROTULO_TIPO_MOVIMENTACAO;

  produtoForm: ProdutoForm = formularioVazio();
  produtoEditandoId: number | null = null;
  erro = '';

  filtroNome = '';
  filtroSku = '';
  filtroFornecedorId: number | null = null;
  filtroSituacao: Situacao = 'todos';
  pagina = 0;
  totalPaginas = 0;
  totalElementos = 0;
  carregando = false;
  erroLista = '';

  entradaProdutoId: number | null = null;
  entradaQuantidade: number | null = null;
  entradaObservacao = '';
  entradaErro = '';
  salvandoEntrada = false;

  movimentacoesProdutoId: number | null = null;
  movimentacoes: Movimentacao[] = [];
  movPagina = 0;
  movTotalPaginas = 0;
  carregandoMovimentacoes = false;

  constructor(
    private produtoService: ProdutoService,
    private fornecedorService: FornecedorService
  ) {}

  get editando(): boolean {
    return this.produtoEditandoId !== null;
  }

  ngOnInit(): void {
    this.carregarProdutos();
    this.carregarFornecedores();
  }

  carregarFornecedores(): void {
    this.fornecedorService.listarTodos().subscribe(res => this.fornecedores = res);
  }

  carregarProdutos(): void {
    this.carregando = true;
    this.produtoService.listar(this.filtroAtual(), {
      page: this.pagina,
      size: TAMANHO_PAGINA,
      sort: 'nome,asc'
    }).subscribe({
      next: res => {
        this.produtos = res.conteudo;
        this.pagina = res.pagina;
        this.totalPaginas = res.totalPaginas;
        this.totalElementos = res.totalElementos;
        this.carregando = false;
      },
      error: (err: unknown) => {
        this.carregando = false;
        this.erroLista = mensagemDeErro(err, 'Não foi possível carregar os produtos.');
      }
    });
  }

  aplicarFiltro(): void {
    this.pagina = 0;
    this.carregarProdutos();
  }

  limparFiltro(): void {
    this.filtroNome = '';
    this.filtroSku = '';
    this.filtroFornecedorId = null;
    this.filtroSituacao = 'todos';
    this.pagina = 0;
    this.carregarProdutos();
  }

  paginaAnterior(): void {
    if (this.pagina > 0) {
      this.pagina--;
      this.carregarProdutos();
    }
  }

  proximaPagina(): void {
    if (this.pagina < this.totalPaginas - 1) {
      this.pagina++;
      this.carregarProdutos();
    }
  }

  salvarProduto(): void {
    this.erro = '';
    const f = this.produtoForm;
    if (f.preco == null) return;

    const operacao = this.produtoEditandoId !== null
      ? this.produtoService.atualizar(this.produtoEditandoId, { nome: f.nome, preco: f.preco, ativo: f.ativo })
      : this.produtoService.criar({ sku: f.sku, nome: f.nome, preco: f.preco, fornecedorId: f.fornecedorId ?? 0 });

    operacao.subscribe({
      next: () => {
        this.resetForm();
        this.carregarProdutos();
      },
      error: (err: unknown) => {
        this.erro = mensagemDeErro(err, 'Não foi possível salvar o produto.');
      }
    });
  }

  editarProduto(produto: Produto): void {
    this.erro = '';
    this.produtoForm = {
      sku: produto.sku,
      nome: produto.nome,
      preco: produto.preco,
      fornecedorId: produto.fornecedor.id,
      ativo: produto.ativo
    };
    this.produtoEditandoId = produto.id;
  }

  resetForm(): void {
    this.produtoForm = formularioVazio();
    this.produtoEditandoId = null;
    this.erro = '';
  }

  desativarProduto(produto: Produto): void {
    if (!confirm(`Deseja realmente desativar o produto ${produto.sku}?`)) return;

    this.erroLista = '';
    this.produtoService.desativar(produto.id).subscribe({
      next: () => {
        if (this.produtoEditandoId === produto.id) {
          this.resetForm();
        }
        this.carregarProdutos();
      },
      error: (err: unknown) => {
        this.erroLista = mensagemDeErro(err, 'Não foi possível desativar o produto.');
      }
    });
  }

  abrirEntrada(produto: Produto): void {
    this.entradaProdutoId = produto.id;
    this.entradaQuantidade = null;
    this.entradaObservacao = '';
    this.entradaErro = '';
  }

  fecharEntrada(): void {
    this.entradaProdutoId = null;
    this.entradaErro = '';
  }

  registrarEntrada(produto: Produto): void {
    if (this.entradaQuantidade == null || this.entradaQuantidade < 1) return;

    this.salvandoEntrada = true;
    this.entradaErro = '';
    this.produtoService.registrarEntrada(produto.id, {
      quantidade: this.entradaQuantidade,
      observacao: this.entradaObservacao.trim() || null
    }).subscribe({
      next: movimentacao => {
        this.salvandoEntrada = false;
        this.produtos = this.produtos.map(p =>
          p.id === produto.id ? { ...p, estoque: movimentacao.saldoApos } : p);
        this.fecharEntrada();
        if (this.movimentacoesProdutoId === produto.id) {
          this.carregarMovimentacoes();
        }
      },
      error: (err: unknown) => {
        this.salvandoEntrada = false;
        this.entradaErro = mensagemDeErro(err, 'Não foi possível registrar a entrada.');
      }
    });
  }

  alternarMovimentacoes(produto: Produto): void {
    if (this.movimentacoesProdutoId === produto.id) {
      this.movimentacoesProdutoId = null;
      this.movimentacoes = [];
      return;
    }
    this.movimentacoesProdutoId = produto.id;
    this.movPagina = 0;
    this.carregarMovimentacoes();
  }

  carregarMovimentacoes(): void {
    if (this.movimentacoesProdutoId === null) return;

    this.carregandoMovimentacoes = true;
    this.produtoService.listarMovimentacoes(this.movimentacoesProdutoId, {
      page: this.movPagina,
      size: TAMANHO_MOVIMENTACOES
    }).subscribe({
      next: res => {
        this.movimentacoes = res.conteudo;
        this.movPagina = res.pagina;
        this.movTotalPaginas = res.totalPaginas;
        this.carregandoMovimentacoes = false;
      },
      error: (err: unknown) => {
        this.carregandoMovimentacoes = false;
        this.erroLista = mensagemDeErro(err, 'Não foi possível carregar as movimentações.');
      }
    });
  }

  movAnterior(): void {
    if (this.movPagina > 0) {
      this.movPagina--;
      this.carregarMovimentacoes();
    }
  }

  movProxima(): void {
    if (this.movPagina < this.movTotalPaginas - 1) {
      this.movPagina++;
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

import { Component, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { CommonModule } from '@angular/common';
import { forkJoin, map } from 'rxjs';
import { EmpresaService } from '../../services/empresa.service';
import { FiltroPedido, PedidoService } from '../../services/pedido.service';
import { ProdutoService } from '../../services/produto.service';
import { Empresa } from '../../models/empresa.model';
import { ItemPedidoRequest, Pedido, StatusPedido } from '../../models/pedido.model';
import { Produto } from '../../models/produto.model';
import { TAMANHO_MAXIMO_PAGINA } from '../../models/pagina.model';
import { mensagemDeErro } from '../../models/problem-detail.model';

interface LinhaItem {
  produtoId: number | null;
  quantidade: number | null;
}

type SituacaoFiltro = 'todos' | StatusPedido;

const TAMANHO_PAGINA = 20;

@Component({
  selector: 'app-pedido',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './pedido.component.html',
  styleUrls: ['./pedido.component.css']
})
export class PedidoComponent implements OnInit {

  empresas: Empresa[] = [];

  empresaId: number | null = null;
  produtosDisponiveis: Produto[] = [];
  carregandoProdutos = false;
  linhas: LinhaItem[] = [];
  salvando = false;
  erro = '';

  pedidos: Pedido[] = [];
  filtroEmpresaId: number | null = null;
  filtroStatus: SituacaoFiltro = 'todos';
  pagina = 0;
  totalPaginas = 0;
  totalElementos = 0;
  carregando = false;
  erroLista = '';
  pedidoExpandidoId: number | null = null;
  cancelandoId: number | null = null;

  constructor(
    private empresaService: EmpresaService,
    private produtoService: ProdutoService,
    private pedidoService: PedidoService
  ) {}

  get total(): number {
    return this.linhas.reduce((soma, l) => soma + (this.subtotal(l) ?? 0), 0);
  }

  ngOnInit(): void {
    this.empresaService.listarTodas().subscribe(res => this.empresas = res);
    this.carregarPedidos();
  }

  onEmpresaChange(id: number | null): void {
    this.empresaId = id;
    this.erro = '';
    if (id === null) {
      this.produtosDisponiveis = [];
      this.linhas = [];
      return;
    }
    this.carregarProdutosDaEmpresa(id);
  }

  adicionarLinha(): void {
    this.linhas = [...this.linhas, { produtoId: null, quantidade: 1 }];
  }

  removerLinha(indice: number): void {
    this.linhas = this.linhas.filter((_, i) => i !== indice);
  }

  produtosParaLinha(indice: number): Produto[] {
    const ocupados = new Set(
      this.linhas
        .filter((_, i) => i !== indice)
        .map(l => l.produtoId)
        .filter((id): id is number => id !== null)
    );
    return this.produtosDisponiveis.filter(p => !ocupados.has(p.id));
  }

  produtoDaLinha(linha: LinhaItem): Produto | null {
    return this.produtosDisponiveis.find(p => p.id === linha.produtoId) ?? null;
  }

  excedeEstoque(linha: LinhaItem): boolean {
    const produto = this.produtoDaLinha(linha);
    return produto !== null && linha.quantidade !== null && linha.quantidade > produto.estoque;
  }

  subtotal(linha: LinhaItem): number | null {
    const produto = this.produtoDaLinha(linha);
    if (!produto || linha.quantidade == null) return null;
    return produto.preco * linha.quantidade;
  }

  salvarPedido(): void {
    const itens = this.itensValidos();
    if (this.empresaId === null || itens === null) {
      this.erro = 'Selecione a empresa e, em cada item, um produto diferente com quantidade maior que zero.';
      return;
    }

    this.salvando = true;
    this.erro = '';
    this.pedidoService.criar({ empresaId: this.empresaId, itens }).subscribe({
      next: () => {
        this.salvando = false;
        this.empresaId = null;
        this.produtosDisponiveis = [];
        this.linhas = [];
        this.pagina = 0;
        this.carregarPedidos();
      },
      error: (err: unknown) => {
        this.salvando = false;
        this.erro = mensagemDeErro(err, 'Não foi possível registrar o pedido.');
      }
    });
  }

  aplicarFiltro(): void {
    this.pagina = 0;
    this.carregarPedidos();
  }

  limparFiltro(): void {
    this.filtroEmpresaId = null;
    this.filtroStatus = 'todos';
    this.pagina = 0;
    this.carregarPedidos();
  }

  paginaAnterior(): void {
    if (this.pagina > 0) {
      this.pagina--;
      this.carregarPedidos();
    }
  }

  proximaPagina(): void {
    if (this.pagina < this.totalPaginas - 1) {
      this.pagina++;
      this.carregarPedidos();
    }
  }

  alternarItens(pedido: Pedido): void {
    this.pedidoExpandidoId = this.pedidoExpandidoId === pedido.id ? null : pedido.id;
  }

  cancelarPedido(pedido: Pedido): void {
    if (!confirm(`Deseja realmente cancelar o pedido nº ${pedido.id}? O estoque será devolvido.`)) return;

    this.erroLista = '';
    this.cancelandoId = pedido.id;
    this.pedidoService.cancelar(pedido.id).subscribe({
      next: atualizado => {
        this.cancelandoId = null;
        this.pedidos = this.pedidos.map(p => p.id === atualizado.id ? atualizado : p);
      },
      error: (err: unknown) => {
        this.cancelandoId = null;
        this.erroLista = mensagemDeErro(err, 'Não foi possível cancelar o pedido.');
      }
    });
  }

  private carregarProdutosDaEmpresa(empresaId: number): void {
    const empresa = this.empresas.find(e => e.id === empresaId);
    const fornecedorIds = empresa?.fornecedores.map(f => f.id) ?? [];

    if (fornecedorIds.length === 0) {
      this.produtosDisponiveis = [];
      this.linhas = [];
      return;
    }

    this.carregandoProdutos = true;
    const consultas = fornecedorIds.map(fornecedorId =>
      this.produtoService.listar(
        { fornecedorId, ativo: true },
        { page: 0, size: TAMANHO_MAXIMO_PAGINA, sort: 'nome,asc' }
      ).pipe(map(res => res.conteudo))
    );

    forkJoin(consultas).subscribe({
      next: listas => {
        this.produtosDisponiveis = listas.flat().sort((a, b) => a.nome.localeCompare(b.nome));
        this.linhas = this.linhas.filter(l => l.produtoId === null || this.produtoDaLinha(l) !== null);
        this.carregandoProdutos = false;
      },
      error: (err: unknown) => {
        this.carregandoProdutos = false;
        this.erro = mensagemDeErro(err, 'Não foi possível carregar os produtos da empresa.');
      }
    });
  }

  private itensValidos(): ItemPedidoRequest[] | null {
    const produtoIds = this.linhas.map(l => l.produtoId);
    if (this.linhas.length === 0 || produtoIds.some(id => id === null)) return null;
    if (new Set(produtoIds).size !== produtoIds.length) return null;

    const itens: ItemPedidoRequest[] = [];
    for (const linha of this.linhas) {
      if (linha.produtoId === null || linha.quantidade === null || linha.quantidade < 1) return null;
      itens.push({ produtoId: linha.produtoId, quantidade: linha.quantidade });
    }
    return itens;
  }

  private carregarPedidos(): void {
    this.carregando = true;
    this.pedidoService.listar(this.filtroAtual(), {
      page: this.pagina,
      size: TAMANHO_PAGINA,
      sort: 'criadoEm,desc'
    }).subscribe({
      next: res => {
        this.pedidos = res.conteudo;
        this.pagina = res.pagina;
        this.totalPaginas = res.totalPaginas;
        this.totalElementos = res.totalElementos;
        this.carregando = false;
      },
      error: (err: unknown) => {
        this.carregando = false;
        this.erroLista = mensagemDeErro(err, 'Não foi possível carregar os pedidos.');
      }
    });
  }

  private filtroAtual(): FiltroPedido {
    return {
      empresaId: this.filtroEmpresaId ?? undefined,
      status: this.filtroStatus === 'todos' ? undefined : this.filtroStatus
    };
  }
}

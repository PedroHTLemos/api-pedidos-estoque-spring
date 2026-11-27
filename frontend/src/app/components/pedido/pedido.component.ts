import { Component, OnInit, computed, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { CommonModule } from '@angular/common';
import { filter, forkJoin, map, switchMap } from 'rxjs';
import { EmpresaService } from '../../services/empresa.service';
import { FiltroPedido, PedidoService } from '../../services/pedido.service';
import { ProdutoService } from '../../services/produto.service';
import { Empresa } from '../../models/empresa.model';
import { ItemPedidoRequest, Pedido, StatusPedido } from '../../models/pedido.model';
import { Produto } from '../../models/produto.model';
import { TAMANHO_MAXIMO_PAGINA } from '../../models/pagina.model';
import { mensagemDeErro } from '../../models/problem-detail.model';
import { ConfirmacaoService } from '../../shared/confirmacao/confirmacao.service';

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

  readonly empresas = signal<Empresa[]>([]);

  readonly empresaId = signal<number | null>(null);
  readonly produtosDisponiveis = signal<Produto[]>([]);
  readonly carregandoProdutos = signal(false);
  readonly linhas = signal<LinhaItem[]>([]);
  readonly salvando = signal(false);
  readonly erro = signal('');

  readonly total = computed(() =>
    this.linhas().reduce((soma, linha) => soma + (this.subtotal(linha) ?? 0), 0));

  readonly opcoesPorLinha = computed(() => {
    const linhas = this.linhas();
    const produtos = this.produtosDisponiveis();
    return linhas.map((_, indice) => {
      const ocupados = new Set(
        linhas
          .filter((_, i) => i !== indice)
          .map(l => l.produtoId)
          .filter((id): id is number => id !== null)
      );
      return produtos.filter(p => !ocupados.has(p.id));
    });
  });

  readonly pedidos = signal<Pedido[]>([]);
  filtroEmpresaId: number | null = null;
  filtroStatus: SituacaoFiltro = 'todos';
  readonly pagina = signal(0);
  readonly totalPaginas = signal(0);
  readonly totalElementos = signal(0);
  readonly carregando = signal(false);
  readonly erroLista = signal('');
  readonly pedidoExpandidoId = signal<number | null>(null);
  readonly cancelandoId = signal<number | null>(null);

  constructor(
    private empresaService: EmpresaService,
    private produtoService: ProdutoService,
    private pedidoService: PedidoService,
    private confirmacao: ConfirmacaoService
  ) {}

  ngOnInit(): void {
    this.empresaService.listarTodas().subscribe(res => this.empresas.set(res));
    this.carregarPedidos();
  }

  onEmpresaChange(id: number | null): void {
    this.empresaId.set(id);
    this.erro.set('');
    if (id === null) {
      this.produtosDisponiveis.set([]);
      this.linhas.set([]);
      return;
    }
    this.carregarProdutosDaEmpresa(id);
  }

  adicionarLinha(): void {
    this.linhas.update(ls => [...ls, { produtoId: null, quantidade: 1 }]);
  }

  removerLinha(indice: number): void {
    this.linhas.update(ls => ls.filter((_, i) => i !== indice));
  }

  atualizarLinha(indice: number, alteracao: Partial<LinhaItem>): void {
    this.linhas.update(ls => ls.map((l, i) => i === indice ? { ...l, ...alteracao } : l));
  }

  produtoDaLinha(linha: LinhaItem): Produto | null {
    return this.produtosDisponiveis().find(p => p.id === linha.produtoId) ?? null;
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
    const empresaId = this.empresaId();
    if (empresaId === null || itens === null) {
      this.erro.set('Selecione a empresa e, em cada item, um produto diferente com quantidade maior que zero.');
      return;
    }

    this.salvando.set(true);
    this.erro.set('');
    this.pedidoService.criar({ empresaId, itens }).subscribe({
      next: () => {
        this.salvando.set(false);
        this.empresaId.set(null);
        this.produtosDisponiveis.set([]);
        this.linhas.set([]);
        this.pagina.set(0);
        this.carregarPedidos();
      },
      error: (err: unknown) => {
        this.salvando.set(false);
        this.erro.set(mensagemDeErro(err, 'Não foi possível registrar o pedido.'));
      }
    });
  }

  aplicarFiltro(): void {
    this.pagina.set(0);
    this.carregarPedidos();
  }

  limparFiltro(): void {
    this.filtroEmpresaId = null;
    this.filtroStatus = 'todos';
    this.pagina.set(0);
    this.carregarPedidos();
  }

  paginaAnterior(): void {
    if (this.pagina() > 0) {
      this.pagina.update(p => p - 1);
      this.carregarPedidos();
    }
  }

  proximaPagina(): void {
    if (this.pagina() < this.totalPaginas() - 1) {
      this.pagina.update(p => p + 1);
      this.carregarPedidos();
    }
  }

  alternarItens(pedido: Pedido): void {
    this.pedidoExpandidoId.update(id => id === pedido.id ? null : pedido.id);
  }

  cancelarPedido(pedido: Pedido): void {
    this.erroLista.set('');
    this.confirmacao.confirmar({
      titulo: 'Cancelar pedido',
      mensagem: `Cancelar o pedido nº ${pedido.id}? O estoque dos itens será devolvido.`,
      textoConfirmar: 'Cancelar pedido',
      perigo: true
    }).pipe(
      filter(confirmada => confirmada),
      switchMap(() => {
        this.cancelandoId.set(pedido.id);
        return this.pedidoService.cancelar(pedido.id);
      })
    ).subscribe({
      next: atualizado => {
        this.cancelandoId.set(null);
        this.pedidos.update(ps => ps.map(p => p.id === atualizado.id ? atualizado : p));
      },
      error: (err: unknown) => {
        this.cancelandoId.set(null);
        this.erroLista.set(mensagemDeErro(err, 'Não foi possível cancelar o pedido.'));
      }
    });
  }

  private carregarProdutosDaEmpresa(empresaId: number): void {
    const empresa = this.empresas().find(e => e.id === empresaId);
    const fornecedorIds = empresa?.fornecedores.map(f => f.id) ?? [];

    if (fornecedorIds.length === 0) {
      this.produtosDisponiveis.set([]);
      this.linhas.set([]);
      return;
    }

    this.carregandoProdutos.set(true);
    const consultas = fornecedorIds.map(fornecedorId =>
      this.produtoService.listar(
        { fornecedorId, ativo: true },
        { page: 0, size: TAMANHO_MAXIMO_PAGINA, sort: 'nome,asc' }
      ).pipe(map(res => res.conteudo))
    );

    forkJoin(consultas).subscribe({
      next: listas => {
        this.produtosDisponiveis.set(listas.flat().sort((a, b) => a.nome.localeCompare(b.nome)));
        this.linhas.update(ls => ls.filter(l => l.produtoId === null || this.produtoDaLinha(l) !== null));
        this.carregandoProdutos.set(false);
      },
      error: (err: unknown) => {
        this.carregandoProdutos.set(false);
        this.erro.set(mensagemDeErro(err, 'Não foi possível carregar os produtos da empresa.'));
      }
    });
  }

  private itensValidos(): ItemPedidoRequest[] | null {
    const linhas = this.linhas();
    const produtoIds = linhas.map(l => l.produtoId);
    if (linhas.length === 0 || produtoIds.some(id => id === null)) return null;
    if (new Set(produtoIds).size !== produtoIds.length) return null;

    const itens: ItemPedidoRequest[] = [];
    for (const linha of linhas) {
      if (linha.produtoId === null || linha.quantidade === null || linha.quantidade < 1) return null;
      itens.push({ produtoId: linha.produtoId, quantidade: linha.quantidade });
    }
    return itens;
  }

  private carregarPedidos(): void {
    this.carregando.set(true);
    this.pedidoService.listar(this.filtroAtual(), {
      page: this.pagina(),
      size: TAMANHO_PAGINA,
      sort: 'criadoEm,desc'
    }).subscribe({
      next: res => {
        this.pedidos.set(res.conteudo);
        this.pagina.set(res.pagina);
        this.totalPaginas.set(res.totalPaginas);
        this.totalElementos.set(res.totalElementos);
        this.carregando.set(false);
      },
      error: (err: unknown) => {
        this.carregando.set(false);
        this.erroLista.set(mensagemDeErro(err, 'Não foi possível carregar os pedidos.'));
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

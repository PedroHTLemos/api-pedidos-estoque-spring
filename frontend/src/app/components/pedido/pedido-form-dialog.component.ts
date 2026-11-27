import { Component, DestroyRef, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import { CurrencyPipe } from '@angular/common';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatSelectModule } from '@angular/material/select';
import { MatButtonModule } from '@angular/material/button';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { forkJoin, finalize, map } from 'rxjs';
import { EmpresaService } from '../../services/empresa.service';
import { PedidoService } from '../../services/pedido.service';
import { ProdutoService } from '../../services/produto.service';
import { Empresa } from '../../models/empresa.model';
import { ItemPedidoRequest } from '../../models/pedido.model';
import { Produto } from '../../models/produto.model';
import { TAMANHO_MAXIMO_PAGINA } from '../../models/pagina.model';
import { mensagemDeErro } from '../../models/problem-detail.model';
import { EmptyStateComponent } from '../../shared/empty-state/empty-state.component';
import { EstoqueChipComponent } from '../../shared/estoque-chip/estoque-chip.component';
import { NotificacaoService } from '../../shared/notificacao/notificacao.service';

interface LinhaItem {
  produtoId: number | null;
  quantidade: number | null;
}

@Component({
  selector: 'app-pedido-form-dialog',
  standalone: true,
  imports: [
    CurrencyPipe,
    ReactiveFormsModule,
    RouterLink,
    MatDialogModule,
    MatFormFieldModule,
    MatSelectModule,
    MatButtonModule,
    MatProgressBarModule,
    EmptyStateComponent,
    EstoqueChipComponent
  ],
  templateUrl: './pedido-form-dialog.component.html',
  styleUrl: './pedido-form-dialog.component.css'
})
export class PedidoFormDialogComponent {

  private readonly dialogRef = inject<MatDialogRef<PedidoFormDialogComponent, boolean>>(MatDialogRef);
  private readonly empresaService = inject(EmpresaService);
  private readonly produtoService = inject(ProdutoService);
  private readonly pedidoService = inject(PedidoService);
  private readonly notificacao = inject(NotificacaoService);
  private readonly destroyRef = inject(DestroyRef);

  readonly empresas = signal<Empresa[]>([]);
  readonly empresaControl = new FormControl<number | null>(null);
  readonly empresaId = toSignal(this.empresaControl.valueChanges, { initialValue: null });

  readonly empresaSelecionada = computed(() => this.empresas().find(e => e.id === this.empresaId()) ?? null);
  readonly semVinculos = computed(() => {
    const empresa = this.empresaSelecionada();
    return empresa !== null && empresa.fornecedores.length === 0;
  });

  readonly produtosDisponiveis = signal<Produto[]>([]);
  readonly carregandoProdutos = signal(false);
  readonly semProdutos = computed(() =>
    this.empresaSelecionada() !== null
    && !this.semVinculos()
    && !this.carregandoProdutos()
    && this.produtosDisponiveis().length === 0);

  readonly linhas = signal<LinhaItem[]>([]);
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

  readonly total = computed(() =>
    this.linhas().reduce((soma, linha) => soma + (this.subtotal(linha) ?? 0), 0));

  readonly salvando = signal(false);
  readonly erro = signal('');

  constructor() {
    this.empresaService.listarTodas().subscribe({
      next: lista => this.empresas.set(lista),
      error: (err: unknown) => this.erro.set(mensagemDeErro(err, 'Não foi possível carregar as empresas.'))
    });
    this.empresaControl.valueChanges
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(id => this.aoTrocarEmpresa(id));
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

  alterarQuantidade(indice: number, evento: Event): void {
    const valor = (evento.target as HTMLInputElement).valueAsNumber;
    this.atualizarLinha(indice, { quantidade: Number.isFinite(valor) ? valor : null });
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

  fechar(): void {
    this.dialogRef.close(false);
  }

  salvar(): void {
    const itens = this.itensValidos();
    const empresaId = this.empresaId();
    if (empresaId === null || itens === null) {
      this.erro.set(this.motivoDeInvalidez());
      return;
    }

    this.salvando.set(true);
    this.erro.set('');
    this.pedidoService.criar({ empresaId, itens }).subscribe({
      next: pedido => {
        this.notificacao.sucesso(`Pedido #${pedido.id} registrado.`);
        this.dialogRef.close(true);
      },
      error: (err: unknown) => {
        this.salvando.set(false);
        this.erro.set(mensagemDeErro(err, 'Não foi possível registrar o pedido.'));
      }
    });
  }

  private aoTrocarEmpresa(empresaId: number | null): void {
    this.erro.set('');
    this.linhas.set([]);
    this.produtosDisponiveis.set([]);
    if (empresaId === null) return;

    const empresa = this.empresas().find(e => e.id === empresaId);
    const fornecedorIds = empresa?.fornecedores.map(f => f.id) ?? [];
    if (fornecedorIds.length === 0) return;

    this.carregandoProdutos.set(true);
    forkJoin(fornecedorIds.map(fornecedorId =>
      this.produtoService.listar(
        { fornecedorId, ativo: true },
        { page: 0, size: TAMANHO_MAXIMO_PAGINA, sort: 'nome,asc' }
      ).pipe(map(res => res.conteudo))
    )).pipe(
      finalize(() => this.carregandoProdutos.set(false)),
      takeUntilDestroyed(this.destroyRef)
    ).subscribe({
      next: listas => this.produtosDisponiveis.set(listas.flat().sort((a, b) => a.nome.localeCompare(b.nome))),
      error: (err: unknown) => this.erro.set(mensagemDeErro(err, 'Não foi possível carregar os produtos da empresa.'))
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
      if (this.excedeEstoque(linha)) return null;
      itens.push({ produtoId: linha.produtoId, quantidade: linha.quantidade });
    }
    return itens;
  }

  private motivoDeInvalidez(): string {
    const linhas = this.linhas();
    if (linhas.some(l => this.excedeEstoque(l))) {
      return 'Há itens com quantidade maior que o estoque disponível.';
    }
    if (linhas.length === 0) {
      return 'Adicione pelo menos um item ao pedido.';
    }
    if (new Set(linhas.map(l => l.produtoId)).size !== linhas.length || linhas.some(l => l.produtoId === null)) {
      return 'Escolha um produto em cada item e não repita produtos.';
    }
    return 'Informe uma quantidade maior que zero em cada item.';
  }
}

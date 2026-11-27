import { Component, DestroyRef, OnInit, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, FormControl, ReactiveFormsModule } from '@angular/forms';
import { MatDialog } from '@angular/material/dialog';
import { MatTableModule } from '@angular/material/table';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatChipsModule } from '@angular/material/chips';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatTooltipModule } from '@angular/material/tooltip';
import { CurrencyPipe } from '@angular/common';
import { filter, finalize, switchMap } from 'rxjs';
import { FornecedorService } from '../../services/fornecedor.service';
import { FiltroProduto, ProdutoService } from '../../services/produto.service';
import { Fornecedor } from '../../models/fornecedor.model';
import { Produto } from '../../models/produto.model';
import { mensagemDeErro } from '../../models/problem-detail.model';
import { ConfirmacaoService } from '../../shared/confirmacao/confirmacao.service';
import { NotificacaoService } from '../../shared/notificacao/notificacao.service';
import { PageHeaderComponent, Migalha } from '../../shared/page-header/page-header.component';
import { EmptyStateComponent } from '../../shared/empty-state/empty-state.component';
import { StatusChipComponent } from '../../shared/status-chip/status-chip.component';
import { EstoqueChipComponent } from '../../shared/estoque-chip/estoque-chip.component';
import { ProdutoFormDialogComponent, ProdutoDialogData } from './produto-form-dialog.component';
import { ProdutoEntradaDialogComponent, ProdutoEntradaDialogData } from './produto-entrada-dialog.component';
import { ProdutoMovimentacoesDialogComponent, ProdutoMovimentacoesDialogData } from './produto-movimentacoes-dialog.component';

type Situacao = 'todos' | 'ativos' | 'inativos';

const TAMANHO_PAGINA = 20;

@Component({
  selector: 'app-produto',
  standalone: true,
  imports: [
    CurrencyPipe,
    ReactiveFormsModule,
    MatTableModule,
    MatPaginatorModule,
    MatButtonModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    MatChipsModule,
    MatProgressBarModule,
    MatTooltipModule,
    PageHeaderComponent,
    EmptyStateComponent,
    StatusChipComponent,
    EstoqueChipComponent
  ],
  templateUrl: './produto.component.html',
  styleUrl: './produto.component.css'
})
export class ProdutoComponent implements OnInit {

  private readonly produtoService = inject(ProdutoService);
  private readonly fornecedorService = inject(FornecedorService);
  private readonly dialog = inject(MatDialog);
  private readonly confirmacao = inject(ConfirmacaoService);
  private readonly notificacao = inject(NotificacaoService);
  private readonly destroyRef = inject(DestroyRef);

  readonly colunas = ['sku', 'nome', 'fornecedor', 'preco', 'estoque', 'situacao', 'acoes'];
  readonly tamanhoPagina = TAMANHO_PAGINA;
  readonly migalhas: Migalha[] = [{ rotulo: 'Operação' }, { rotulo: 'Produtos' }];
  readonly situacoes: { valor: Situacao; rotulo: string }[] = [
    { valor: 'todos', rotulo: 'Todos' },
    { valor: 'ativos', rotulo: 'Ativos' },
    { valor: 'inativos', rotulo: 'Inativos' }
  ];

  readonly fornecedores = signal<Fornecedor[]>([]);

  readonly filtroForm = inject(FormBuilder).nonNullable.group({
    nome: '',
    sku: '',
    fornecedorId: new FormControl<number | null>(null),
    situacao: 'todos' as Situacao
  });
  private readonly filtro = signal<FiltroProduto>({});

  readonly dados = signal<Produto[]>([]);
  readonly pagina = signal(0);
  readonly total = signal(0);
  readonly carregando = signal(false);

  ngOnInit(): void {
    this.fornecedorService.listarTodos().subscribe({
      next: lista => this.fornecedores.set(lista),
      error: (err: unknown) => this.notificacao.erro(mensagemDeErro(err, 'Não foi possível carregar os fornecedores.'))
    });
    this.filtroForm.controls.situacao.valueChanges
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(() => this.aplicarFiltro());
    this.carregar();
  }

  aplicarFiltro(): void {
    const valores = this.filtroForm.getRawValue();
    this.filtro.set({
      nome: valores.nome.trim(),
      sku: valores.sku.trim(),
      fornecedorId: valores.fornecedorId ?? undefined,
      ativo: valores.situacao === 'todos' ? undefined : valores.situacao === 'ativos'
    });
    this.pagina.set(0);
    this.carregar();
  }

  limparFiltro(): void {
    this.filtroForm.reset({ nome: '', sku: '', fornecedorId: null, situacao: 'todos' }, { emitEvent: false });
    this.aplicarFiltro();
  }

  onPage(evento: PageEvent): void {
    this.pagina.set(evento.pageIndex);
    this.carregar();
  }

  novo(): void {
    this.abrirFormulario(null);
  }

  editar(produto: Produto): void {
    this.abrirFormulario(produto);
  }

  registrarEntrada(produto: Produto): void {
    const data: ProdutoEntradaDialogData = { produto };
    this.dialog.open(ProdutoEntradaDialogComponent, { data, width: '520px', autoFocus: 'first-tabbable' })
      .afterClosed()
      .subscribe(movimentacao => {
        if (movimentacao) this.carregar();
      });
  }

  verMovimentacoes(produto: Produto): void {
    const data: ProdutoMovimentacoesDialogData = { produto };
    this.dialog.open(ProdutoMovimentacoesDialogComponent, { data, width: '760px', autoFocus: 'dialog' });
  }

  desativar(produto: Produto): void {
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
        this.notificacao.sucesso('Produto desativado.');
        this.carregar();
      },
      error: (err: unknown) => this.notificacao.erro(mensagemDeErro(err, 'Não foi possível desativar o produto.'))
    });
  }

  private abrirFormulario(produto: Produto | null): void {
    const data: ProdutoDialogData = { produto };
    this.dialog.open(ProdutoFormDialogComponent, { data, width: '640px', autoFocus: 'first-tabbable' })
      .afterClosed()
      .subscribe(salvou => {
        if (salvou) this.carregar();
      });
  }

  private carregar(): void {
    this.carregando.set(true);
    this.produtoService.listar(this.filtro(), {
      page: this.pagina(),
      size: TAMANHO_PAGINA,
      sort: 'nome,asc'
    }).pipe(
      finalize(() => this.carregando.set(false)),
      takeUntilDestroyed(this.destroyRef)
    ).subscribe({
      next: res => {
        this.dados.set(res.conteudo);
        this.pagina.set(res.pagina);
        this.total.set(res.totalElementos);
      },
      error: (err: unknown) => this.notificacao.erro(mensagemDeErro(err, 'Não foi possível carregar os produtos.'))
    });
  }
}

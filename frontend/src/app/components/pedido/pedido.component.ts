import { Component, DestroyRef, OnInit, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { CurrencyPipe, DatePipe } from '@angular/common';
import { FormBuilder, FormControl, ReactiveFormsModule } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { MatDialog } from '@angular/material/dialog';
import { MatTableModule } from '@angular/material/table';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatSelectModule } from '@angular/material/select';
import { MatChipsModule } from '@angular/material/chips';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatTooltipModule } from '@angular/material/tooltip';
import { filter, finalize, switchMap } from 'rxjs';
import { EmpresaService } from '../../services/empresa.service';
import { FiltroPedido, PedidoService } from '../../services/pedido.service';
import { Empresa } from '../../models/empresa.model';
import { Pedido, StatusPedido } from '../../models/pedido.model';
import { mensagemDeErro } from '../../models/problem-detail.model';
import { ConfirmacaoService } from '../../shared/confirmacao/confirmacao.service';
import { NotificacaoService } from '../../shared/notificacao/notificacao.service';
import { PageHeaderComponent, Migalha } from '../../shared/page-header/page-header.component';
import { EmptyStateComponent } from '../../shared/empty-state/empty-state.component';
import { StatusChipComponent, TipoStatus } from '../../shared/status-chip/status-chip.component';
import { PedidoFormDialogComponent } from './pedido-form-dialog.component';
import { PedidoDetalheDialogComponent, PedidoDetalheDialogData } from './pedido-detalhe-dialog.component';

type SituacaoFiltro = 'todos' | StatusPedido;

const TAMANHO_PAGINA = 20;

const ROTULO_STATUS: Record<StatusPedido, { tipo: TipoStatus; texto: string }> = {
  CONFIRMADO: { tipo: 'sucesso', texto: 'Confirmado' },
  CANCELADO: { tipo: 'neutro', texto: 'Cancelado' }
};

@Component({
  selector: 'app-pedido',
  standalone: true,
  imports: [
    CurrencyPipe,
    DatePipe,
    ReactiveFormsModule,
    MatTableModule,
    MatPaginatorModule,
    MatButtonModule,
    MatFormFieldModule,
    MatSelectModule,
    MatChipsModule,
    MatProgressBarModule,
    MatTooltipModule,
    PageHeaderComponent,
    EmptyStateComponent,
    StatusChipComponent
  ],
  templateUrl: './pedido.component.html',
  styleUrl: './pedido.component.css'
})
export class PedidoComponent implements OnInit {

  private readonly pedidoService = inject(PedidoService);
  private readonly empresaService = inject(EmpresaService);
  private readonly dialog = inject(MatDialog);
  private readonly confirmacao = inject(ConfirmacaoService);
  private readonly notificacao = inject(NotificacaoService);
  private readonly destroyRef = inject(DestroyRef);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);

  readonly colunas = ['numero', 'empresa', 'criadoEm', 'itens', 'total', 'status', 'criadoPor', 'acoes'];
  readonly tamanhoPagina = TAMANHO_PAGINA;
  readonly migalhas: Migalha[] = [{ rotulo: 'Operação' }, { rotulo: 'Pedidos' }];
  readonly situacoes: { valor: SituacaoFiltro; rotulo: string }[] = [
    { valor: 'todos', rotulo: 'Todos' },
    { valor: 'CONFIRMADO', rotulo: 'Confirmados' },
    { valor: 'CANCELADO', rotulo: 'Cancelados' }
  ];

  readonly empresas = signal<Empresa[]>([]);

  readonly filtroForm = inject(FormBuilder).nonNullable.group({
    empresaId: new FormControl<number | null>(null),
    status: 'todos' as SituacaoFiltro
  });
  private readonly filtro = signal<FiltroPedido>({});

  readonly dados = signal<Pedido[]>([]);
  readonly pagina = signal(0);
  readonly total = signal(0);
  readonly carregando = signal(false);
  readonly cancelandoId = signal<number | null>(null);

  ngOnInit(): void {
    this.empresaService.listarTodas().subscribe({
      next: lista => this.empresas.set(lista),
      error: (err: unknown) => this.notificacao.erro(mensagemDeErro(err, 'Não foi possível carregar as empresas.'))
    });
    this.filtroForm.valueChanges
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(() => this.aplicarFiltro());
    this.route.queryParamMap
      .pipe(
        filter(params => params.has('novo')),
        takeUntilDestroyed(this.destroyRef)
      )
      .subscribe(() => {
        this.router.navigate([], { relativeTo: this.route, queryParams: { novo: null }, queryParamsHandling: 'merge', replaceUrl: true });
        this.novo();
      });
    this.carregar();
  }

  aplicarFiltro(): void {
    const valores = this.filtroForm.getRawValue();
    this.filtro.set({
      empresaId: valores.empresaId ?? undefined,
      status: valores.status === 'todos' ? undefined : valores.status
    });
    this.pagina.set(0);
    this.carregar();
  }

  limparFiltro(): void {
    this.filtroForm.reset({ empresaId: null, status: 'todos' }, { emitEvent: false });
    this.aplicarFiltro();
  }

  onPage(evento: PageEvent): void {
    this.pagina.set(evento.pageIndex);
    this.carregar();
  }

  rotuloStatus(status: StatusPedido): { tipo: TipoStatus; texto: string } {
    return ROTULO_STATUS[status];
  }

  novo(): void {
    this.dialog.open(PedidoFormDialogComponent, { width: '880px', autoFocus: 'first-tabbable' })
      .afterClosed()
      .subscribe(salvou => {
        if (salvou) {
          this.pagina.set(0);
          this.carregar();
        }
      });
  }

  verItens(pedido: Pedido): void {
    const data: PedidoDetalheDialogData = { pedido };
    this.dialog.open(PedidoDetalheDialogComponent, { data, width: '720px', autoFocus: 'dialog' });
  }

  cancelar(pedido: Pedido): void {
    this.confirmacao.confirmar({
      titulo: 'Cancelar pedido',
      mensagem: `Cancelar o pedido #${pedido.id}? O estoque dos itens será devolvido.`,
      textoConfirmar: 'Cancelar pedido',
      perigo: true
    }).pipe(
      filter(confirmada => confirmada),
      switchMap(() => {
        this.cancelandoId.set(pedido.id);
        return this.pedidoService.cancelar(pedido.id).pipe(
          finalize(() => this.cancelandoId.set(null))
        );
      }),
      takeUntilDestroyed(this.destroyRef)
    ).subscribe({
      next: atualizado => {
        this.dados.update(ps => ps.map(p => p.id === atualizado.id ? atualizado : p));
        this.notificacao.sucesso(`Pedido #${atualizado.id} cancelado. Estoque devolvido.`);
      },
      error: (err: unknown) => this.notificacao.erro(mensagemDeErro(err, 'Não foi possível cancelar o pedido.'))
    });
  }

  private carregar(): void {
    this.carregando.set(true);
    this.pedidoService.listar(this.filtro(), {
      page: this.pagina(),
      size: TAMANHO_PAGINA,
      sort: 'criadoEm,desc'
    }).pipe(
      finalize(() => this.carregando.set(false)),
      takeUntilDestroyed(this.destroyRef)
    ).subscribe({
      next: res => {
        this.dados.set(res.conteudo);
        this.pagina.set(res.pagina);
        this.total.set(res.totalElementos);
      },
      error: (err: unknown) => this.notificacao.erro(mensagemDeErro(err, 'Não foi possível carregar os pedidos.'))
    });
  }
}

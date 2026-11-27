import { Component, DestroyRef, OnInit, computed, inject, signal } from '@angular/core';
import { CurrencyPipe, DatePipe } from '@angular/common';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { MatTableModule } from '@angular/material/table';
import { finalize } from 'rxjs';
import { PainelService } from '../../services/painel.service';
import { PainelResponse, PedidoRecente } from '../../models/painel.model';
import { StatusPedido } from '../../models/pedido.model';
import { mensagemDeErro } from '../../models/problem-detail.model';
import { PageHeaderComponent } from '../../shared/page-header/page-header.component';
import { EmptyStateComponent } from '../../shared/empty-state/empty-state.component';
import { StatusChipComponent, TipoStatus } from '../../shared/status-chip/status-chip.component';
import { EstoqueChipComponent } from '../../shared/estoque-chip/estoque-chip.component';
import { NotificacaoService } from '../../shared/notificacao/notificacao.service';

const ROTULO_STATUS: Record<StatusPedido, { tipo: TipoStatus; texto: string }> = {
  CONFIRMADO: { tipo: 'sucesso', texto: 'Confirmado' },
  CANCELADO: { tipo: 'neutro', texto: 'Cancelado' }
};

@Component({
  selector: 'app-painel',
  standalone: true,
  imports: [
    RouterLink,
    CurrencyPipe,
    DatePipe,
    MatTableModule,
    PageHeaderComponent,
    EmptyStateComponent,
    StatusChipComponent,
    EstoqueChipComponent
  ],
  templateUrl: './painel.component.html',
  styleUrl: './painel.component.css'
})
export class PainelComponent implements OnInit {

  private readonly painelService = inject(PainelService);
  private readonly notificacao = inject(NotificacaoService);
  private readonly destroyRef = inject(DestroyRef);

  readonly dados = signal<PainelResponse | null>(null);
  readonly carregando = signal(false);
  readonly colunasEstoque = ['produto', 'fornecedor', 'estoque'];

  readonly semEstoque = computed(() => this.dados()?.produtos.semEstoque ?? 0);
  readonly estoqueCritico = computed(() => this.dados()?.estoqueCritico ?? []);
  readonly pedidosRecentes = computed(() => this.dados()?.pedidosRecentes ?? []);

  readonly statusDe = (pedido: PedidoRecente) => ROTULO_STATUS[pedido.status];
  readonly rotuloPessoasFisicas = computed(() =>
    this.dados()?.fornecedores.pessoasFisicas === 1 ? 'pessoa física' : 'pessoas físicas');

  ngOnInit(): void {
    this.carregar();
  }

  private carregar(): void {
    this.carregando.set(true);
    this.painelService.obter().pipe(
      finalize(() => this.carregando.set(false)),
      takeUntilDestroyed(this.destroyRef)
    ).subscribe({
      next: dados => this.dados.set(dados),
      error: (err: unknown) => this.notificacao.erro(mensagemDeErro(err, 'Não foi possível carregar o painel.'))
    });
  }
}

import { Component, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { DatePipe } from '@angular/common';
import { MAT_DIALOG_DATA, MatDialogModule } from '@angular/material/dialog';
import { MatTableModule } from '@angular/material/table';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatButtonModule } from '@angular/material/button';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { finalize } from 'rxjs';
import { ProdutoService } from '../../services/produto.service';
import { Produto } from '../../models/produto.model';
import { Movimentacao, ROTULO_TIPO_MOVIMENTACAO, TipoMovimentacao } from '../../models/movimentacao.model';
import { mensagemDeErro } from '../../models/problem-detail.model';
import { NotificacaoService } from '../../shared/notificacao/notificacao.service';
import { EstoqueChipComponent } from '../../shared/estoque-chip/estoque-chip.component';

export interface ProdutoMovimentacoesDialogData {
  produto: Produto;
}

const TAMANHO_PAGINA = 10;

@Component({
  selector: 'app-produto-movimentacoes-dialog',
  standalone: true,
  imports: [
    DatePipe,
    MatDialogModule,
    MatTableModule,
    MatPaginatorModule,
    MatButtonModule,
    MatProgressBarModule,
    EstoqueChipComponent
  ],
  templateUrl: './produto-movimentacoes-dialog.component.html',
  styleUrl: './produto-movimentacoes-dialog.component.css'
})
export class ProdutoMovimentacoesDialogComponent {

  private readonly dados = inject<ProdutoMovimentacoesDialogData>(MAT_DIALOG_DATA);
  private readonly produtoService = inject(ProdutoService);
  private readonly notificacao = inject(NotificacaoService);
  private readonly destroyRef = inject(DestroyRef);

  readonly produto = this.dados.produto;
  readonly colunas = ['criadoEm', 'tipo', 'quantidade', 'saldoApos', 'pedido', 'usuario'];
  readonly tamanhoPagina = TAMANHO_PAGINA;

  readonly movimentacoes = signal<Movimentacao[]>([]);
  readonly pagina = signal(0);
  readonly total = signal(0);
  readonly carregando = signal(false);

  constructor() {
    this.carregar();
  }

  rotuloTipo(tipo: TipoMovimentacao): string {
    return ROTULO_TIPO_MOVIMENTACAO[tipo];
  }

  onPage(evento: PageEvent): void {
    this.pagina.set(evento.pageIndex);
    this.carregar();
  }

  private carregar(): void {
    this.carregando.set(true);
    this.produtoService.listarMovimentacoes(this.produto.id, {
      page: this.pagina(),
      size: TAMANHO_PAGINA
    }).pipe(
      finalize(() => this.carregando.set(false)),
      takeUntilDestroyed(this.destroyRef)
    ).subscribe({
      next: res => {
        this.movimentacoes.set(res.conteudo);
        this.total.set(res.totalElementos);
      },
      error: (err: unknown) => this.notificacao.erro(mensagemDeErro(err, 'Não foi possível carregar as movimentações.'))
    });
  }
}

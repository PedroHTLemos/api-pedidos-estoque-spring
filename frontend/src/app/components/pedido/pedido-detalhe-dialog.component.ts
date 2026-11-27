import { Component, inject } from '@angular/core';
import { CurrencyPipe, DatePipe } from '@angular/common';
import { MAT_DIALOG_DATA, MatDialogModule } from '@angular/material/dialog';
import { MatButtonModule } from '@angular/material/button';
import { Pedido, StatusPedido } from '../../models/pedido.model';
import { StatusChipComponent, TipoStatus } from '../../shared/status-chip/status-chip.component';

export interface PedidoDetalheDialogData {
  pedido: Pedido;
}

const ROTULO_STATUS: Record<StatusPedido, { tipo: TipoStatus; texto: string }> = {
  CONFIRMADO: { tipo: 'sucesso', texto: 'Confirmado' },
  CANCELADO: { tipo: 'neutro', texto: 'Cancelado' }
};

@Component({
  selector: 'app-pedido-detalhe-dialog',
  standalone: true,
  imports: [CurrencyPipe, DatePipe, MatDialogModule, MatButtonModule, StatusChipComponent],
  templateUrl: './pedido-detalhe-dialog.component.html',
  styleUrl: './pedido-detalhe-dialog.component.css'
})
export class PedidoDetalheDialogComponent {

  readonly pedido = inject<PedidoDetalheDialogData>(MAT_DIALOG_DATA).pedido;
  readonly status = ROTULO_STATUS[this.pedido.status];
}

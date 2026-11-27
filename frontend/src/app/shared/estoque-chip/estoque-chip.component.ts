import { Component, computed, input } from '@angular/core';
import { StatusChipComponent, TipoStatus } from '../status-chip/status-chip.component';

export const LIMITE_ESTOQUE_CRITICO = 5;

export function classificarEstoque(estoque: number): { tipo: TipoStatus; texto: string } {
  if (estoque === 0) {
    return { tipo: 'perigo', texto: 'Esgotado' };
  }
  return {
    tipo: estoque <= LIMITE_ESTOQUE_CRITICO ? 'aviso' : 'neutro',
    texto: `${estoque} un.`
  };
}

@Component({
  selector: 'app-estoque-chip',
  standalone: true,
  imports: [StatusChipComponent],
  template: '<app-status-chip [tipo]="situacao().tipo" [texto]="situacao().texto" />'
})
export class EstoqueChipComponent {
  readonly estoque = input.required<number>();
  readonly situacao = computed(() => classificarEstoque(this.estoque()));
}

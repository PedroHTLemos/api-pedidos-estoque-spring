import { Component, input } from '@angular/core';

export type TipoStatus = 'sucesso' | 'perigo' | 'aviso' | 'neutro';

@Component({
  selector: 'app-status-chip',
  standalone: true,
  templateUrl: './status-chip.component.html',
  styleUrl: './status-chip.component.css'
})
export class StatusChipComponent {
  readonly tipo = input<TipoStatus>('neutro');
  readonly texto = input.required<string>();
  readonly icone = input('');
}

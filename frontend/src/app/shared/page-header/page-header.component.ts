import { Component, input } from '@angular/core';
import { RouterLink } from '@angular/router';

export interface Migalha {
  rotulo: string;
  rota?: string;
}

@Component({
  selector: 'app-page-header',
  standalone: true,
  imports: [RouterLink],
  templateUrl: './page-header.component.html',
  styleUrl: './page-header.component.css'
})
export class PageHeaderComponent {
  readonly titulo = input.required<string>();
  readonly subtitulo = input('');
  readonly migalhas = input<Migalha[]>([]);
}

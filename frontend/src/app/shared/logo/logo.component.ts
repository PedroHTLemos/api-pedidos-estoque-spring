import { Component, input } from '@angular/core';

export type VarianteLogo = 'clara' | 'escura';

@Component({
  selector: 'app-logo',
  standalone: true,
  templateUrl: './logo.component.html',
  styleUrl: './logo.component.css'
})
export class LogoComponent {
  readonly variante = input<VarianteLogo>('escura');
}

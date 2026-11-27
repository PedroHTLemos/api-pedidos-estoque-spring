import { AfterContentInit, Directive, inject, input } from '@angular/core';
import { NgControl } from '@angular/forms';
import { TipoMascara, aplicarMascara } from './mascara';

@Directive({
  selector: 'input[mascara]',
  standalone: true
})
export class MascaraDirective implements AfterContentInit {

  readonly mascara = input.required<TipoMascara>();

  private readonly ngControl = inject(NgControl, { self: true, optional: true });

  ngAfterContentInit(): void {
    this.ngControl?.valueChanges?.subscribe(valor => {
      const texto = valor ?? '';
      const mascarado = aplicarMascara(String(texto), this.mascara());
      if (mascarado !== texto) {
        this.ngControl?.control?.setValue(mascarado);
      }
    });
  }
}

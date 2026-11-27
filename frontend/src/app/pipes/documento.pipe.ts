import { Pipe, PipeTransform } from '@angular/core';

@Pipe({
  name: 'documento',
  standalone: true
})
export class DocumentoPipe implements PipeTransform {

  transform(valor: string | null | undefined): string | null | undefined {
    if (valor == null || !/^\d+$/.test(valor)) {
      return valor;
    }

    if (valor.length === 11) {
      return valor.replace(/^(\d{3})(\d{3})(\d{3})(\d{2})$/, '$1.$2.$3-$4');
    }

    if (valor.length === 14) {
      return valor.replace(/^(\d{2})(\d{3})(\d{3})(\d{4})(\d{2})$/, '$1.$2.$3/$4-$5');
    }

    return valor;
  }
}

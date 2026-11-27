import { HttpErrorResponse } from '@angular/common/http';
import { FormGroup } from '@angular/forms';
import { ProblemDetail } from '../../models/problem-detail.model';

export function aplicarErrosDoServidor(form: FormGroup, erro: unknown, padrao: string): string {
  const corpo = erro instanceof HttpErrorResponse ? (erro.error as ProblemDetail | null) : null;
  const restantes: string[] = [];

  for (const item of corpo?.erros ?? []) {
    const controle = form.get(item.campo);
    if (controle) {
      controle.setErrors({ servidor: item.mensagem });
      controle.markAsTouched();
    } else {
      restantes.push(`${item.campo}: ${item.mensagem}`);
    }
  }

  return [corpo?.detail ?? padrao, ...restantes].join(' ');
}

import { HttpErrorResponse } from '@angular/common/http';

export interface ErroCampo {
  campo: string;
  mensagem: string;
}

export interface ProblemDetail {
  type?: string;
  title?: string;
  status?: number;
  detail?: string;
  erros?: ErroCampo[];
}

export function mensagemDeErro(erro: unknown, padrao: string): string {
  if (!(erro instanceof HttpErrorResponse)) {
    return padrao;
  }

  const corpo = erro.error as ProblemDetail | null;
  if (!corpo || typeof corpo !== 'object' || !corpo.detail) {
    return padrao;
  }

  const campos = (corpo.erros ?? []).map(e => `${e.campo}: ${e.mensagem}`);
  return campos.length ? `${corpo.detail} ${campos.join('; ')}` : corpo.detail;
}

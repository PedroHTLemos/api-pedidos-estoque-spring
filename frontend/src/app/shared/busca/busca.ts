import { somenteDigitos } from '../mascara/mascara';

export function normalizar(texto: string): string {
  return texto.normalize('NFD').replace(/[̀-ͯ]/g, '').toLowerCase().trim();
}

export function pesquisaCorresponde(texto: string, documento: string, termo: string): boolean {
  const t = normalizar(termo);
  const digitos = somenteDigitos(termo);
  return normalizar(texto).includes(t) || (digitos.length > 0 && somenteDigitos(documento).includes(digitos));
}

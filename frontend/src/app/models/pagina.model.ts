export interface PageResponse<T> {
  conteudo: T[];
  pagina: number;
  tamanho: number;
  totalElementos: number;
  totalPaginas: number;
}

export interface Paginacao {
  page: number;
  size: number;
  sort: string;
}

export const TAMANHO_MAXIMO_PAGINA = 100;

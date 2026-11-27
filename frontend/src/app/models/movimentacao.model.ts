export type TipoMovimentacao = 'ENTRADA' | 'SAIDA_PEDIDO' | 'ESTORNO_CANCELAMENTO';

export const ROTULO_TIPO_MOVIMENTACAO: Record<TipoMovimentacao, string> = {
  ENTRADA: 'Entrada',
  SAIDA_PEDIDO: 'Saída por pedido',
  ESTORNO_CANCELAMENTO: 'Estorno de cancelamento'
};

export interface Movimentacao {
  id: number;
  tipo: TipoMovimentacao;
  quantidade: number;
  saldoApos: number;
  pedidoId: number | null;
  observacao: string | null;
  usuario: string;
  criadoEm: string;
}

export interface EntradaEstoqueRequest {
  quantidade: number;
  observacao: string | null;
}

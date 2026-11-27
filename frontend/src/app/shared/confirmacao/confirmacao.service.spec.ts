import { TestBed } from '@angular/core/testing';
import { MatDialog } from '@angular/material/dialog';
import { of } from 'rxjs';
import { describe, it, expect, vi } from 'vitest';
import { ConfirmacaoService } from './confirmacao.service';

function configurar(resultadoDoDialogo: unknown) {
  const open = vi.fn((_componente: unknown, _config: unknown) => ({
    afterClosed: () => of(resultadoDoDialogo)
  }));
  TestBed.configureTestingModule({
    providers: [{ provide: MatDialog, useValue: { open } }]
  });
  return { service: TestBed.inject(ConfirmacaoService), open };
}

function resolver(observavel: { subscribe: (f: (v: boolean) => void) => unknown }): boolean | undefined {
  let valor: boolean | undefined;
  observavel.subscribe(v => valor = v);
  return valor;
}

describe('ConfirmacaoService', () => {
  it('devolve true quando o usuário confirma', () => {
    const { service } = configurar(true);
    expect(resolver(service.confirmar({ titulo: 'Excluir', mensagem: 'Tem certeza?' }))).toBe(true);
  });

  it('devolve false quando o usuário cancela', () => {
    const { service } = configurar(false);
    expect(resolver(service.confirmar({ titulo: 'Excluir', mensagem: 'Tem certeza?' }))).toBe(false);
  });

  it('devolve false quando o diálogo é fechado sem resposta', () => {
    const { service } = configurar(undefined);
    expect(resolver(service.confirmar({ titulo: 'Excluir', mensagem: 'Tem certeza?' }))).toBe(false);
  });

  it('abre o diálogo com as opções recebidas', () => {
    const { service, open } = configurar(true);
    resolver(service.confirmar({ titulo: 'Excluir empresa', mensagem: 'Sem volta.', textoConfirmar: 'Excluir', perigo: true }));
    expect(open).toHaveBeenCalledTimes(1);
    expect(open.mock.calls[0][1]).toMatchObject({
      data: { titulo: 'Excluir empresa', mensagem: 'Sem volta.', textoConfirmar: 'Excluir', perigo: true }
    });
  });
});

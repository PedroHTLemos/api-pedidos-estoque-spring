import { describe, expect, it } from 'vitest';
import { CepPipe } from './cep.pipe';

describe('CepPipe', () => {
  const pipe = new CepPipe();

  it('formata CEP com 8 dígitos', () => {
    expect(pipe.transform('01001000')).toBe('01001-000');
  });

  it('devolve valor com tamanho inesperado como veio', () => {
    expect(pipe.transform('0100100')).toBe('0100100');
    expect(pipe.transform('010010000')).toBe('010010000');
  });

  it('devolve valor já formatado ou não numérico como veio', () => {
    expect(pipe.transform('01001-000')).toBe('01001-000');
    expect(pipe.transform('0100100a')).toBe('0100100a');
  });

  it('devolve string vazia como veio', () => {
    expect(pipe.transform('')).toBe('');
  });

  it('devolve null e undefined como vieram', () => {
    expect(pipe.transform(null)).toBeNull();
    expect(pipe.transform(undefined)).toBeUndefined();
  });
});

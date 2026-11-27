import { describe, expect, it } from 'vitest';
import { DocumentoPipe } from './documento.pipe';

describe('DocumentoPipe', () => {
  const pipe = new DocumentoPipe();

  it('formata CPF com 11 dígitos', () => {
    expect(pipe.transform('12345678901')).toBe('123.456.789-01');
  });

  it('formata CNPJ com 14 dígitos', () => {
    expect(pipe.transform('12345678000195')).toBe('12.345.678/0001-95');
  });

  it('devolve valor com tamanho inesperado como veio', () => {
    expect(pipe.transform('123')).toBe('123');
    expect(pipe.transform('1234567890123')).toBe('1234567890123');
    expect(pipe.transform('123456789012345')).toBe('123456789012345');
  });

  it('devolve valor já formatado ou não numérico como veio', () => {
    expect(pipe.transform('123.456.789-01')).toBe('123.456.789-01');
    expect(pipe.transform('1234567890a')).toBe('1234567890a');
  });

  it('devolve string vazia como veio', () => {
    expect(pipe.transform('')).toBe('');
  });

  it('devolve null e undefined como vieram', () => {
    expect(pipe.transform(null)).toBeNull();
    expect(pipe.transform(undefined)).toBeUndefined();
  });
});

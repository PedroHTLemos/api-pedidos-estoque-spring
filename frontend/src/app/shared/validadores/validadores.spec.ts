import { describe, it, expect } from 'vitest';
import { cnpjValido, cpfValido, mensagemDeValidacao } from './validadores';
import { FormControl, Validators } from '@angular/forms';

describe('cpfValido e cnpjValido', () => {
  it('aceita documentos com dígitos verificadores corretos', () => {
    expect(cpfValido('52998224725')).toBe(true);
    expect(cnpjValido('11222333000181')).toBe(true);
  });

  it('recusa dígitos verificadores errados e sequências repetidas', () => {
    expect(cpfValido('52998224724')).toBe(false);
    expect(cpfValido('11111111111')).toBe(false);
    expect(cnpjValido('11222333000182')).toBe(false);
    expect(cnpjValido('00000000000000')).toBe(false);
  });
});

describe('mensagemDeValidacao', () => {
  it('prioriza a mensagem devolvida pelo servidor', () => {
    const controle = new FormControl('x', Validators.required);
    controle.setErrors({ required: true, servidor: 'Já existe um cadastro com este CNPJ.' });
    expect(mensagemDeValidacao(controle)).toBe('Já existe um cadastro com este CNPJ.');
  });

  it('traduz erros de validação do cliente', () => {
    const controle = new FormControl('', Validators.required);
    controle.updateValueAndValidity();
    expect(mensagemDeValidacao(controle)).toBe('Campo obrigatório.');
    expect(mensagemDeValidacao(null)).toBe('');
  });
});

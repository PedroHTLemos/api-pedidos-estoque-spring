import { AbstractControl, ValidationErrors, ValidatorFn } from '@angular/forms';
import { somenteDigitos } from '../mascara/mascara';

function digitoVerificador(base: string, pesos: number[]): number {
  const soma = base.split('').reduce((acc, n, i) => acc + Number(n) * pesos[i], 0);
  const resto = soma % 11;
  return resto < 2 ? 0 : 11 - resto;
}

function todosIguais(d: string): boolean {
  return /^(\d)\1+$/.test(d);
}

export function cpfValido(d: string): boolean {
  if (d.length !== 11 || todosIguais(d)) return false;
  const primeiro = digitoVerificador(d.slice(0, 9), [10, 9, 8, 7, 6, 5, 4, 3, 2]);
  const segundo = digitoVerificador(d.slice(0, 9) + primeiro, [11, 10, 9, 8, 7, 6, 5, 4, 3, 2]);
  return d === d.slice(0, 9) + primeiro + segundo;
}

export function cnpjValido(d: string): boolean {
  if (d.length !== 14 || todosIguais(d)) return false;
  const primeiro = digitoVerificador(d.slice(0, 12), [5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2]);
  const segundo = digitoVerificador(d.slice(0, 12) + primeiro, [6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2]);
  return d === d.slice(0, 12) + primeiro + segundo;
}

export const cnpjValidator: ValidatorFn = (control: AbstractControl): ValidationErrors | null => {
  const d = somenteDigitos(String(control.value ?? ''));
  if (!d) return null;
  return cnpjValido(d) ? null : { cnpj: true };
};

export const cpfCnpjValidator: ValidatorFn = (control: AbstractControl): ValidationErrors | null => {
  const d = somenteDigitos(String(control.value ?? ''));
  if (!d) return null;
  const valido = d.length === 11 ? cpfValido(d) : d.length === 14 ? cnpjValido(d) : false;
  return valido ? null : { documento: true };
};

export const cepValidator: ValidatorFn = (control: AbstractControl): ValidationErrors | null => {
  const d = somenteDigitos(String(control.value ?? ''));
  if (!d) return null;
  return d.length === 8 ? null : { cep: true };
};

export const dataNaoFuturaValidator: ValidatorFn = (control: AbstractControl): ValidationErrors | null => {
  const valor = String(control.value ?? '');
  if (!valor) return null;
  const hoje = new Date().toISOString().slice(0, 10);
  return valor < hoje ? null : { dataFutura: true };
};

export function mensagemDeValidacao(controle: AbstractControl | null): string {
  const erros = controle?.errors;
  if (!erros) return '';
  if (erros['servidor']) return erros['servidor'];
  if (erros['viacep']) return erros['viacep'];
  if (erros['required']) return 'Campo obrigatório.';
  if (erros['email']) return 'Informe um e-mail válido.';
  if (erros['maxlength']) return `Use no máximo ${erros['maxlength'].requiredLength} caracteres.`;
  if (erros['cep']) return 'O CEP deve ter 8 dígitos.';
  if (erros['cnpj']) return 'CNPJ inválido.';
  if (erros['documento']) return 'CPF ou CNPJ inválido.';
  if (erros['dataFutura']) return 'A data não pode estar no futuro.';
  if (erros['min']) return `Informe um valor maior ou igual a ${erros['min'].min}.`;
  if (erros['pattern']) return 'Use apenas números inteiros.';
  return 'Valor inválido.';
}

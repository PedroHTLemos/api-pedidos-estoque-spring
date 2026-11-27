export type TipoMascara = 'cpf-cnpj' | 'cep';

export function somenteDigitos(valor: string): string {
  return valor.replace(/\D/g, '');
}

export function aplicarMascara(valor: string, tipo: TipoMascara): string {
  const digitos = somenteDigitos(valor);
  return tipo === 'cep' ? mascaraCep(digitos) : mascaraCpfCnpj(digitos);
}

function mascaraCep(digitos: string): string {
  const cep = digitos.slice(0, 8);
  return cep.length > 5 ? `${cep.slice(0, 5)}-${cep.slice(5)}` : cep;
}

function mascaraCpfCnpj(digitos: string): string {
  const documento = digitos.slice(0, 14);
  return documento.length <= 11 ? mascaraCpf(documento) : mascaraCnpj(documento);
}

function mascaraCpf(d: string): string {
  let s = d.slice(0, 3);
  if (d.length > 3) s += `.${d.slice(3, 6)}`;
  if (d.length > 6) s += `.${d.slice(6, 9)}`;
  if (d.length > 9) s += `-${d.slice(9, 11)}`;
  return s;
}

function mascaraCnpj(d: string): string {
  let s = d.slice(0, 2);
  if (d.length > 2) s += `.${d.slice(2, 5)}`;
  if (d.length > 5) s += `.${d.slice(5, 8)}`;
  if (d.length > 8) s += `/${d.slice(8, 12)}`;
  if (d.length > 12) s += `-${d.slice(12, 14)}`;
  return s;
}

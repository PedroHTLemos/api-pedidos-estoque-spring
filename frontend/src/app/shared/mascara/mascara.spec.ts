import { Component, provideZonelessChangeDetection } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { describe, it, expect } from 'vitest';
import { TipoMascara, aplicarMascara } from './mascara';
import { MascaraDirective } from './mascara.directive';

describe('aplicarMascara', () => {
  it('formata um CPF completo', () => {
    expect(aplicarMascara('12345678901', 'cpf-cnpj')).toBe('123.456.789-01');
  });

  it('formata um CNPJ completo', () => {
    expect(aplicarMascara('12345678000195', 'cpf-cnpj')).toBe('12.345.678/0001-95');
  });

  it('formata um CPF parcialmente enquanto é digitado', () => {
    expect(aplicarMascara('1234', 'cpf-cnpj')).toBe('123.4');
    expect(aplicarMascara('1234567', 'cpf-cnpj')).toBe('123.456.7');
  });

  it('formata um CEP completo e parcial', () => {
    expect(aplicarMascara('01001000', 'cep')).toBe('01001-000');
    expect(aplicarMascara('0100', 'cep')).toBe('0100');
    expect(aplicarMascara('0100100', 'cep')).toBe('01001-00');
  });

  it('aceita valor colado já com pontuação', () => {
    expect(aplicarMascara('  12.345.678/0001-95 ', 'cpf-cnpj')).toBe('12.345.678/0001-95');
    expect(aplicarMascara('123.456.789-01', 'cpf-cnpj')).toBe('123.456.789-01');
    expect(aplicarMascara('01001-000', 'cep')).toBe('01001-000');
    expect(aplicarMascara('CEP 01001-000', 'cep')).toBe('01001-000');
  });

  it('descarta dígitos além do tamanho máximo', () => {
    expect(aplicarMascara('123456789012345', 'cpf-cnpj')).toBe('12.345.678/9012-34');
    expect(aplicarMascara('010010001', 'cep')).toBe('01001-000');
  });

  it('devolve vazio para vazio ou sem dígitos', () => {
    expect(aplicarMascara('', 'cpf-cnpj')).toBe('');
    expect(aplicarMascara('abc', 'cep')).toBe('');
  });
});

@Component({
  selector: 'app-host-mascara',
  standalone: true,
  imports: [ReactiveFormsModule, MascaraDirective],
  template: '<input [formControl]="controle" [mascara]="tipo" />'
})
class HostMascaraComponent {
  readonly controle = new FormControl('', { nonNullable: true });
  tipo: TipoMascara = 'cpf-cnpj';
}

describe('MascaraDirective', () => {
  function criar(tipo: TipoMascara) {
    TestBed.configureTestingModule({
      providers: [provideZonelessChangeDetection()],
      imports: [HostMascaraComponent]
    });
    const fixture = TestBed.createComponent(HostMascaraComponent);
    fixture.componentInstance.tipo = tipo;
    fixture.detectChanges();
    const input: HTMLInputElement = fixture.nativeElement.querySelector('input');
    const digitar = (valor: string) => {
      input.value = valor;
      input.dispatchEvent(new Event('input'));
    };
    return { host: fixture.componentInstance, input, digitar };
  }

  it('mascara o CPF/CNPJ digitado no controle e no campo', () => {
    const { host, input, digitar } = criar('cpf-cnpj');
    digitar('12345678000195');
    expect(host.controle.value).toBe('12.345.678/0001-95');
    expect(input.value).toBe('12.345.678/0001-95');
  });

  it('mascara o CEP colado com pontuação', () => {
    const { host, input, digitar } = criar('cep');
    digitar('01001-000');
    expect(host.controle.value).toBe('01001-000');
    expect(input.value).toBe('01001-000');
    digitar('0100100');
    expect(host.controle.value).toBe('01001-00');
  });
});

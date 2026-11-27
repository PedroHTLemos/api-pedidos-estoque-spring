import { TestBed } from '@angular/core/testing';
import { LOCALE_ID, provideZonelessChangeDetection } from '@angular/core';
import { registerLocaleData } from '@angular/common';
import localePt from '@angular/common/locales/pt';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { afterEach, beforeAll, beforeEach, describe, expect, it, vi } from 'vitest';
import { environment } from '../../../environments/environment';
import { PainelComponent } from './painel.component';
import { PainelResponse } from '../../models/painel.model';
import { NotificacaoService } from '../../shared/notificacao/notificacao.service';

const dados: PainelResponse = {
  empresas: 3,
  fornecedores: { total: 8, pessoasFisicas: 5 },
  produtos: { ativos: 42, semEstoque: 2 },
  pedidosNoMes: { quantidade: 17, faturado: 12345.6 },
  estoqueCritico: [
    { id: 1, sku: 'PRD-001', nome: 'Parafuso', fornecedor: 'Fornecedor A', estoque: 0 },
    { id: 2, sku: 'PRD-002', nome: 'Porca', fornecedor: 'Fornecedor B', estoque: 3 }
  ],
  pedidosRecentes: [{
    id: 99,
    empresa: 'Empresa Alfa',
    quantidadeItens: 2,
    total: 150,
    status: 'CONFIRMADO',
    criadoEm: '2026-11-27T09:15:00'
  }]
};

describe('PainelComponent (zoneless)', () => {
  let httpMock: HttpTestingController;
  let notificacao: { erro: ReturnType<typeof vi.fn>; sucesso: ReturnType<typeof vi.fn> };

  beforeAll(() => {
    registerLocaleData(localePt, 'pt-BR');
  });

  beforeEach(() => {
    notificacao = { erro: vi.fn(), sucesso: vi.fn() };
    TestBed.configureTestingModule({
      providers: [
        provideZonelessChangeDetection(),
        { provide: LOCALE_ID, useValue: 'pt-BR' },
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([]),
        { provide: NotificacaoService, useValue: notificacao }
      ]
    });
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  function carregar(resposta: PainelResponse) {
    const fixture = TestBed.createComponent(PainelComponent);
    fixture.detectChanges();
    httpMock.expectOne(`${environment.apiUrl}/painel`).flush(resposta);
    return fixture;
  }

  function seletor(fixture: { nativeElement: HTMLElement }, nome: string): HTMLElement | null {
    return (fixture.nativeElement as HTMLElement).querySelector(`[data-teste="${nome}"]`);
  }

  it('renderiza os números dos indicadores e o faturado em BRL', async () => {
    const fixture = carregar(dados);
    await fixture.whenStable();

    expect(seletor(fixture, 'empresas')?.textContent?.trim()).toBe('3');
    expect(seletor(fixture, 'fornecedores')?.textContent?.trim()).toBe('8');
    expect(seletor(fixture, 'produtos')?.textContent?.trim()).toBe('42');
    expect(seletor(fixture, 'pedidos')?.textContent?.trim()).toBe('17');
    expect(seletor(fixture, 'faturado')?.textContent).toContain('R$');
    expect(seletor(fixture, 'faturado')?.textContent).toContain('12.345,60');
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('5 pessoas físicas');
  });

  it('mostra "N sem estoque" em vermelho #B91C1C quando N é maior que zero', async () => {
    const fixture = carregar(dados);
    await fixture.whenStable();

    const semEstoque = seletor(fixture, 'sem-estoque');
    expect(semEstoque?.textContent?.trim()).toBe('2 sem estoque');
    expect(semEstoque?.classList.contains('alerta-sem-estoque')).toBe(true);
    expect(getComputedStyle(semEstoque as HTMLElement).color).toBe('rgb(185, 28, 28)');
  });

  it('mostra "0 sem estoque" em cinza secundário #64748B quando N é zero', async () => {
    const fixture = carregar({ ...dados, produtos: { ativos: 3, semEstoque: 0 } });
    await fixture.whenStable();

    const semEstoque = seletor(fixture, 'sem-estoque');
    expect(semEstoque?.textContent?.trim()).toBe('0 sem estoque');
    expect(semEstoque?.classList.contains('alerta-sem-estoque')).toBe(false);
    expect(getComputedStyle(semEstoque as HTMLElement).color).toBe('rgb(100, 116, 139)');
  });

  it('usa a mesma cor de chip para estoque: zero em erro e até o limite em alerta', async () => {
    const fixture = carregar(dados);
    await fixture.whenStable();

    const host = fixture.nativeElement as HTMLElement;
    const esgotado = Array.from(host.querySelectorAll('.chip')).find(c => c.textContent?.trim() === 'Esgotado');
    const unidades = Array.from(host.querySelectorAll('.chip')).find(c => c.textContent?.trim() === '3 un.');

    expect(esgotado?.classList.contains('chip-perigo')).toBe(true);
    expect(unidades?.classList.contains('chip-aviso')).toBe(true);
  });

  it('mostra o estado vazio quando não há estoque crítico nem pedidos', async () => {
    const fixture = carregar({
      ...dados,
      produtos: { ativos: 0, semEstoque: 0 },
      estoqueCritico: [],
      pedidosRecentes: []
    });
    await fixture.whenStable();

    const texto = (fixture.nativeElement as HTMLElement).textContent ?? '';
    expect(texto).toContain('Nenhum produto com estoque baixo.');
    expect(texto).toContain('Nenhum pedido registrado.');
    expect(seletor(fixture, 'sem-estoque')?.classList.contains('alerta-sem-estoque')).toBe(false);
  });

  it('avisa por notificação quando a consulta falha e mantém os indicadores vazios', async () => {
    const fixture = TestBed.createComponent(PainelComponent);
    fixture.detectChanges();
    httpMock.expectOne(`${environment.apiUrl}/painel`)
      .flush({ detail: 'erro interno' }, { status: 500, statusText: 'Erro' });
    await fixture.whenStable();

    expect(notificacao.erro).toHaveBeenCalledTimes(1);
    expect(seletor(fixture, 'empresas')?.textContent?.trim()).toBe('—');
  });
});

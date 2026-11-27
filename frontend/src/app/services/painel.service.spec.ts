import { TestBed } from '@angular/core/testing';
import { provideZonelessChangeDetection } from '@angular/core';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { environment } from '../../environments/environment';
import { PainelResponse } from '../models/painel.model';
import { PainelService } from './painel.service';

const resposta: PainelResponse = {
  empresas: 3,
  fornecedores: { total: 8, pessoasFisicas: 5 },
  produtos: { ativos: 42, semEstoque: 2 },
  pedidosNoMes: { quantidade: 17, faturado: 12345.6 },
  estoqueCritico: [{ id: 1, sku: 'PRD-001', nome: 'Parafuso', fornecedor: 'Fornecedor A', estoque: 0 }],
  pedidosRecentes: [{
    id: 99,
    empresa: 'Empresa Alfa',
    quantidadeItens: 2,
    total: 150,
    status: 'CONFIRMADO',
    criadoEm: '2026-11-27T09:15:00'
  }]
};

describe('PainelService', () => {
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideZonelessChangeDetection(),
        provideHttpClient(),
        provideHttpClientTesting()
      ]
    });
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('consulta GET /painel e devolve o painel tipado', () => {
    const service = TestBed.inject(PainelService);
    let recebido: PainelResponse | undefined;

    service.obter().subscribe(dados => recebido = dados);

    const req = httpMock.expectOne(`${environment.apiUrl}/painel`);
    expect(req.request.method).toBe('GET');
    req.flush(resposta);

    expect(recebido).toEqual(resposta);
  });
});

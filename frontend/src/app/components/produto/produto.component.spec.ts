import { TestBed } from '@angular/core/testing';
import { provideZonelessChangeDetection } from '@angular/core';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { describe, it, expect, beforeEach, afterEach } from 'vitest';
import { environment } from '../../../environments/environment';
import { ProdutoComponent } from './produto.component';
import { PageResponse } from '../../models/pagina.model';
import { Produto } from '../../models/produto.model';

function produto(id: number, sku: string, nome: string): Produto {
  return {
    id,
    sku,
    nome,
    preco: 10,
    estoque: 0,
    ativo: true,
    fornecedor: { id: 1, nome: 'Fornecedor Teste', cpfCnpj: '12345678901' },
    criadoEm: '2026-01-01T10:00:00'
  };
}

function pagina(conteudo: Produto[]): PageResponse<Produto> {
  return { conteudo, pagina: 0, tamanho: 20, totalElementos: conteudo.length, totalPaginas: 1 };
}

describe('ProdutoComponent (zoneless)', () => {
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideZonelessChangeDetection(),
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([])
      ]
    });
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('mostra os produtos carregados na requisição inicial, sem nenhum clique', async () => {
    const fixture = TestBed.createComponent(ProdutoComponent);
    fixture.detectChanges();

    httpMock.expectOne(req => req.url === `${environment.apiUrl}/produtos`).flush(
      pagina([produto(1, 'SKU-ALFA', 'Produto Alfa'), produto(2, 'SKU-BETA', 'Produto Beta')])
    );
    httpMock.match(req => req.url === `${environment.apiUrl}/fornecedores`).forEach(r => r.flush([]));

    await fixture.whenStable();

    const texto = (fixture.nativeElement as HTMLElement).textContent ?? '';
    expect(texto).toContain('SKU-ALFA');
    expect(texto).toContain('SKU-BETA');
    const rotulo = (fixture.nativeElement as HTMLElement).querySelector('.mat-mdc-paginator-range-label')?.textContent ?? '';
    expect(rotulo).toContain('of 2');
  });
});

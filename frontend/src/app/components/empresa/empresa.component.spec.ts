import { TestBed } from '@angular/core/testing';
import { provideZonelessChangeDetection } from '@angular/core';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { describe, it, expect, beforeEach, afterEach } from 'vitest';
import { environment } from '../../../environments/environment';
import { EmpresaComponent } from './empresa.component';
import { PageResponse } from '../../models/pagina.model';
import { Empresa } from '../../models/empresa.model';

function empresa(id: number, nomeFantasia: string): Empresa {
  return { id, cnpj: '12345678000195', nomeFantasia, cep: '30130100', uf: 'MG', fornecedores: [] };
}

function pagina(conteudo: Empresa[]): PageResponse<Empresa> {
  return { conteudo, pagina: 0, tamanho: 20, totalElementos: conteudo.length, totalPaginas: 1 };
}

describe('EmpresaComponent (zoneless)', () => {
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

  it('mostra as empresas carregadas na requisição inicial, sem nenhum clique', async () => {
    const fixture = TestBed.createComponent(EmpresaComponent);
    fixture.detectChanges();

    httpMock.expectOne(req => req.url === `${environment.apiUrl}/empresas`).flush(
      pagina([empresa(1, 'Empresa Alfa'), empresa(2, 'Empresa Beta')])
    );
    httpMock.match(req => req.url === `${environment.apiUrl}/fornecedores`).forEach(r => r.flush([]));

    await fixture.whenStable();

    const linhas = (fixture.nativeElement as HTMLElement).querySelectorAll('tr.mat-mdc-row');
    const textos = Array.from(linhas).map(tr => tr.textContent ?? '');
    expect(textos.some(t => t.includes('Empresa Alfa'))).toBe(true);
    expect(textos.some(t => t.includes('Empresa Beta'))).toBe(true);
    const rotulo = (fixture.nativeElement as HTMLElement).querySelector('.mat-mdc-paginator-range-label')?.textContent ?? '';
    expect(rotulo).toContain('of 2');
  });
});

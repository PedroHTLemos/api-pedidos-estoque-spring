import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable, map } from 'rxjs';
import { environment } from '../../environments/environment';
import { Empresa, EmpresaRequest, EmpresaUpdateRequest } from '../models/empresa.model';
import { PageResponse, Paginacao, TAMANHO_MAXIMO_PAGINA } from '../models/pagina.model';

export interface FiltroEmpresa {
  nome?: string;
  cnpj?: string;
}

@Injectable({
  providedIn: 'root'
})
export class EmpresaService {

  private api = `${environment.apiUrl}/empresas`;

  constructor(private http: HttpClient) {}

  listar(filtro: FiltroEmpresa, paginacao: Paginacao): Observable<PageResponse<Empresa>> {
    let params = new HttpParams()
      .set('page', paginacao.page)
      .set('size', paginacao.size)
      .set('sort', paginacao.sort);
    if (filtro.nome) {
      params = params.set('nome', filtro.nome);
    }
    if (filtro.cnpj) {
      params = params.set('cnpj', filtro.cnpj);
    }
    return this.http.get<PageResponse<Empresa>>(this.api, { params });
  }

  listarTodas(): Observable<Empresa[]> {
    return this.listar({}, { page: 0, size: TAMANHO_MAXIMO_PAGINA, sort: 'nomeFantasia,asc' })
      .pipe(map(pagina => pagina.conteudo));
  }

  criar(empresa: EmpresaRequest): Observable<Empresa> {
    return this.http.post<Empresa>(this.api, empresa);
  }

  atualizar(id: number, empresa: EmpresaUpdateRequest): Observable<Empresa> {
    return this.http.put<Empresa>(`${this.api}/${id}`, empresa);
  }

  excluir(id: number): Observable<void> {
    return this.http.delete<void>(`${this.api}/${id}`);
  }

  buscarPorId(id: number): Observable<Empresa> {
    return this.http.get<Empresa>(`${this.api}/${id}`);
  }
}

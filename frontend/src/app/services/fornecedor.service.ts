import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable, map } from 'rxjs';
import { environment } from '../../environments/environment';
import {
  Fornecedor,
  FornecedorRequest,
  FornecedorUpdateRequest
} from '../models/fornecedor.model';
import { PageResponse, Paginacao, TAMANHO_MAXIMO_PAGINA } from '../models/pagina.model';

export interface FiltroFornecedor {
  nome?: string;
  cpfCnpj?: string;
}

@Injectable({
  providedIn: 'root'
})
export class FornecedorService {

  private baseUrl = `${environment.apiUrl}/fornecedores`;

  constructor(private http: HttpClient) {}

  listar(filtro: FiltroFornecedor, paginacao: Paginacao): Observable<PageResponse<Fornecedor>> {
    let params = new HttpParams()
      .set('page', paginacao.page)
      .set('size', paginacao.size)
      .set('sort', paginacao.sort);
    if (filtro.nome) {
      params = params.set('nome', filtro.nome);
    }
    if (filtro.cpfCnpj) {
      params = params.set('cpfCnpj', filtro.cpfCnpj);
    }
    return this.http.get<PageResponse<Fornecedor>>(this.baseUrl, { params });
  }

  listarTodos(): Observable<Fornecedor[]> {
    return this.listar({}, { page: 0, size: TAMANHO_MAXIMO_PAGINA, sort: 'nome,asc' })
      .pipe(map(pagina => pagina.conteudo));
  }

  criar(fornecedor: FornecedorRequest): Observable<Fornecedor> {
    return this.http.post<Fornecedor>(this.baseUrl, fornecedor);
  }

  atualizar(id: number, fornecedor: FornecedorUpdateRequest): Observable<Fornecedor> {
    return this.http.put<Fornecedor>(`${this.baseUrl}/${id}`, fornecedor);
  }

  deletar(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${id}`);
  }
}

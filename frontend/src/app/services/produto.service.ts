import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { EntradaEstoqueRequest, Movimentacao } from '../models/movimentacao.model';
import { Produto, ProdutoRequest, ProdutoUpdateRequest } from '../models/produto.model';
import { PageResponse, Paginacao } from '../models/pagina.model';

export interface FiltroProduto {
  nome?: string;
  sku?: string;
  fornecedorId?: number;
  ativo?: boolean;
}

@Injectable({
  providedIn: 'root'
})
export class ProdutoService {

  private api = `${environment.apiUrl}/produtos`;

  constructor(private http: HttpClient) {}

  listar(filtro: FiltroProduto, paginacao: Paginacao): Observable<PageResponse<Produto>> {
    let params = new HttpParams()
      .set('page', paginacao.page)
      .set('size', paginacao.size)
      .set('sort', paginacao.sort);
    if (filtro.nome) {
      params = params.set('nome', filtro.nome);
    }
    if (filtro.sku) {
      params = params.set('sku', filtro.sku);
    }
    if (filtro.fornecedorId != null) {
      params = params.set('fornecedorId', filtro.fornecedorId);
    }
    if (filtro.ativo != null) {
      params = params.set('ativo', filtro.ativo);
    }
    return this.http.get<PageResponse<Produto>>(this.api, { params });
  }

  criar(produto: ProdutoRequest): Observable<Produto> {
    return this.http.post<Produto>(this.api, produto);
  }

  atualizar(id: number, produto: ProdutoUpdateRequest): Observable<Produto> {
    return this.http.put<Produto>(`${this.api}/${id}`, produto);
  }

  desativar(id: number): Observable<void> {
    return this.http.delete<void>(`${this.api}/${id}`);
  }

  registrarEntrada(id: number, entrada: EntradaEstoqueRequest): Observable<Movimentacao> {
    return this.http.post<Movimentacao>(`${this.api}/${id}/entradas`, entrada);
  }

  listarMovimentacoes(id: number, paginacao: Pick<Paginacao, 'page' | 'size'>): Observable<PageResponse<Movimentacao>> {
    const params = new HttpParams()
      .set('page', paginacao.page)
      .set('size', paginacao.size);
    return this.http.get<PageResponse<Movimentacao>>(`${this.api}/${id}/movimentacoes`, { params });
  }
}

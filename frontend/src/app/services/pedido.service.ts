import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { Pedido, PedidoRequest, StatusPedido } from '../models/pedido.model';
import { PageResponse, Paginacao } from '../models/pagina.model';

export interface FiltroPedido {
  empresaId?: number;
  status?: StatusPedido;
}

@Injectable({
  providedIn: 'root'
})
export class PedidoService {

  private api = `${environment.apiUrl}/pedidos`;

  constructor(private http: HttpClient) {}

  listar(filtro: FiltroPedido, paginacao: Paginacao): Observable<PageResponse<Pedido>> {
    let params = new HttpParams()
      .set('page', paginacao.page)
      .set('size', paginacao.size)
      .set('sort', paginacao.sort);
    if (filtro.empresaId != null) {
      params = params.set('empresaId', filtro.empresaId);
    }
    if (filtro.status) {
      params = params.set('status', filtro.status);
    }
    return this.http.get<PageResponse<Pedido>>(this.api, { params });
  }

  criar(pedido: PedidoRequest): Observable<Pedido> {
    return this.http.post<Pedido>(this.api, pedido);
  }

  cancelar(id: number): Observable<Pedido> {
    return this.http.post<Pedido>(`${this.api}/${id}/cancelamento`, null);
  }
}

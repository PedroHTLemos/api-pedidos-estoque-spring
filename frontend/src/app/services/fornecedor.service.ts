import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import {
  Fornecedor,
  FornecedorRequest,
  FornecedorUpdateRequest
} from '../models/fornecedor.model';

@Injectable({
  providedIn: 'root'
})
export class FornecedorService {

  private baseUrl = `${environment.apiUrl}/fornecedores`;

  constructor(private http: HttpClient) {}

  listar(): Observable<Fornecedor[]> {
    return this.http.get<Fornecedor[]>(this.baseUrl);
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

  buscar(nome: string, cpfCnpj: string): Observable<Fornecedor[]> {
    const params = new HttpParams()
      .set('nome', nome)
      .set('cpfCnpj', cpfCnpj);
    return this.http.get<Fornecedor[]>(`${this.baseUrl}/buscar`, { params });
  }
}

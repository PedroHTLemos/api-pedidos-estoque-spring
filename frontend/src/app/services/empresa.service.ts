import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { Empresa, EmpresaRequest, EmpresaUpdateRequest } from '../models/empresa.model';

@Injectable({
  providedIn: 'root'
})
export class EmpresaService {

  private api = `${environment.apiUrl}/empresas`;

  constructor(private http: HttpClient) {}

  listar(): Observable<Empresa[]> {
    return this.http.get<Empresa[]>(this.api);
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

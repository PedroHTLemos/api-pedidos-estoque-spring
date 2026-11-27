import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { PainelResponse } from '../models/painel.model';

@Injectable({
  providedIn: 'root'
})
export class PainelService {

  private readonly http = inject(HttpClient);
  private readonly api = `${environment.apiUrl}/painel`;

  obter(): Observable<PainelResponse> {
    return this.http.get<PainelResponse>(this.api);
  }
}

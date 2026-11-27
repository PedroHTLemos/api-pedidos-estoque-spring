import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, map, throwError } from 'rxjs';

export interface LocalidadeCep {
  cidade: string;
  uf: string;
}

interface ViaCepResposta {
  localidade?: string;
  uf?: string;
  erro?: boolean;
}

@Injectable({
  providedIn: 'root'
})
export class CepService {

  constructor(private http: HttpClient) {}

  consultar(cep: string): Observable<LocalidadeCep> {
    const digitos = cep.replace(/\D/g, '');

    if (digitos.length !== 8) {
      return throwError(() => new Error('CEP deve ter 8 dígitos.'));
    }

    return this.http.get<ViaCepResposta>(`https://viacep.com.br/ws/${digitos}/json/`).pipe(
      map(res => {
        if (res.erro || !res.uf) {
          throw new Error('CEP não encontrado.');
        }
        return { cidade: res.localidade ?? '', uf: res.uf };
      })
    );
  }
}

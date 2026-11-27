import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, tap } from 'rxjs';
import { environment } from '../../environments/environment';

export interface LoginResponse {
  token: string;
  tipo: string;
  expiresIn: number;
}

export interface RegistroPayload {
  nome: string;
  email: string;
  senha: string;
}

const TOKEN_KEY = 'token';

@Injectable({
  providedIn: 'root'
})
export class AuthService {

  private api = `${environment.apiUrl}/auth`;

  constructor(private http: HttpClient) {}

  login(email: string, senha: string): Observable<LoginResponse> {
    return this.http.post<LoginResponse>(`${this.api}/login`, { email, senha })
      .pipe(tap(res => localStorage.setItem(TOKEN_KEY, res.token)));
  }

  registrar(dados: RegistroPayload): Observable<unknown> {
    return this.http.post(`${this.api}/register`, dados);
  }

  getToken(): string | null {
    return localStorage.getItem(TOKEN_KEY);
  }

  estaLogado(): boolean {
    return !!this.getToken();
  }

  emailDoUsuario(): string | null {
    const token = this.getToken();
    if (!token) return null;
    try {
      const base64 = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
      const payload = JSON.parse(atob(base64.padEnd(base64.length + (4 - (base64.length % 4)) % 4, '=')));
      return typeof payload.sub === 'string' ? payload.sub : null;
    } catch {
      return null;
    }
  }

  logout(): void {
    localStorage.removeItem(TOKEN_KEY);
  }
}

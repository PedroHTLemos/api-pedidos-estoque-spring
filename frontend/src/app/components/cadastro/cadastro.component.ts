import { Component } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../services/auth.service';

@Component({
  selector: 'app-cadastro',
  standalone: true,
  imports: [FormsModule, RouterLink],
  templateUrl: './cadastro.component.html',
  styleUrls: ['./cadastro.component.css']
})
export class CadastroComponent {

  nome = '';
  email = '';
  senha = '';
  erro = '';
  carregando = false;

  constructor(private auth: AuthService, private router: Router) {}

  cadastrar() {
    this.erro = '';
    this.carregando = true;

    this.auth.registrar({ nome: this.nome, email: this.email, senha: this.senha }).subscribe({
      next: () => {
        this.carregando = false;
        this.router.navigate(['/login']);
      },
      error: (err: HttpErrorResponse) => {
        this.carregando = false;
        // Regra de negócio (ex.: e-mail já cadastrado) volta como texto; validação, como objeto.
        this.erro = err.status === 400 && typeof err.error === 'string'
          ? err.error
          : 'Não foi possível concluir o cadastro. Verifique os dados.';
      }
    });
  }
}

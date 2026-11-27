import { Component, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../services/auth.service';
import { mensagemDeErro } from '../../models/problem-detail.model';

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
  readonly erro = signal('');
  readonly carregando = signal(false);

  constructor(private auth: AuthService, private router: Router) {}

  cadastrar() {
    this.erro.set('');
    this.carregando.set(true);

    this.auth.registrar({ nome: this.nome, email: this.email, senha: this.senha }).subscribe({
      next: () => {
        this.carregando.set(false);
        this.router.navigate(['/login']);
      },
      error: (err: unknown) => {
        this.carregando.set(false);
        this.erro.set(mensagemDeErro(err, 'Não foi possível concluir o cadastro. Verifique os dados.'));
      }
    });
  }
}

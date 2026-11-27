import { Component, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { BreakpointObserver } from '@angular/cdk/layout';
import { NavigationEnd, Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { MatSidenavModule } from '@angular/material/sidenav';
import { MatButtonModule } from '@angular/material/button';
import { filter } from 'rxjs';
import { AuthService } from '../services/auth.service';
import { LogoComponent } from '../shared/logo/logo.component';

interface ItemMenu {
  rota: string;
  rotulo: string;
  icone: string;
  exato?: boolean;
}

interface GrupoMenu {
  titulo: string;
  itens: ItemMenu[];
}

const GRUPOS_MENU: GrupoMenu[] = [
  {
    titulo: 'Visão geral',
    itens: [{ rota: '/', rotulo: 'Painel', icone: 'dashboard', exato: true }]
  },
  {
    titulo: 'Cadastros',
    itens: [
      { rota: '/empresas', rotulo: 'Empresas', icone: 'domain' },
      { rota: '/fornecedores', rotulo: 'Fornecedores', icone: 'groups' },
      { rota: '/relacoes', rotulo: 'Vínculos', icone: 'hub' }
    ]
  },
  {
    titulo: 'Operação',
    itens: [
      { rota: '/produtos', rotulo: 'Produtos', icone: 'inventory_2' },
      { rota: '/pedidos', rotulo: 'Pedidos', icone: 'receipt_long' }
    ]
  }
];

function iniciaisDe(email: string): string {
  const partes = email.split('@')[0].split(/[._\-+]/).filter(p => p.length > 0);
  const letras = partes.length >= 2 ? partes[0][0] + partes[1][0] : (partes[0] ?? '').slice(0, 2);
  return letras.toUpperCase();
}

@Component({
  selector: 'app-layout',
  standalone: true,
  imports: [
    RouterOutlet,
    RouterLink,
    RouterLinkActive,
    MatSidenavModule,
    MatButtonModule,
    LogoComponent
  ],
  templateUrl: './layout.component.html',
  styleUrl: './layout.component.css'
})
export class LayoutComponent {

  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly breakpoints = inject(BreakpointObserver);

  readonly grupos = GRUPOS_MENU;
  readonly email = this.auth.emailDoUsuario() ?? '';
  readonly iniciais = iniciaisDe(this.email || 'nx');
  readonly telaEstreita = signal(false);
  readonly menuAberto = signal(true);

  constructor() {
    this.breakpoints.observe('(max-width: 900px)')
      .pipe(takeUntilDestroyed())
      .subscribe(estado => {
        this.telaEstreita.set(estado.matches);
        this.menuAberto.set(!estado.matches);
      });

    this.router.events
      .pipe(
        filter(evento => evento instanceof NavigationEnd),
        takeUntilDestroyed()
      )
      .subscribe(() => {
        if (this.telaEstreita()) {
          this.menuAberto.set(false);
        }
      });
  }

  alternarMenu(): void {
    this.menuAberto.update(aberto => !aberto);
  }

  fecharMenu(): void {
    this.menuAberto.set(false);
  }

  sair(): void {
    this.auth.logout();
    this.router.navigateByUrl('/login');
  }
}

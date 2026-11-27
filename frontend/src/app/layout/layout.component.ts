import { Component, inject, signal } from '@angular/core';
import { takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import { BreakpointObserver } from '@angular/cdk/layout';
import { ActivatedRouteSnapshot, NavigationEnd, Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { MatSidenavModule } from '@angular/material/sidenav';
import { MatToolbarModule } from '@angular/material/toolbar';
import { MatListModule } from '@angular/material/list';
import { MatIconModule } from '@angular/material/icon';
import { MatButtonModule } from '@angular/material/button';
import { MatMenuModule } from '@angular/material/menu';
import { filter, map, startWith } from 'rxjs';
import { AuthService } from '../services/auth.service';

interface ItemMenu {
  rota: string;
  rotulo: string;
  icone: string;
}

const ITENS_MENU: ItemMenu[] = [
  { rota: '/', rotulo: 'Início', icone: 'home' },
  { rota: '/empresas', rotulo: 'Empresas', icone: 'domain' },
  { rota: '/fornecedores', rotulo: 'Fornecedores', icone: 'groups' },
  { rota: '/relacoes', rotulo: 'Relações', icone: 'hub' },
  { rota: '/produtos', rotulo: 'Produtos', icone: 'inventory_2' },
  { rota: '/pedidos', rotulo: 'Pedidos', icone: 'receipt_long' }
];

@Component({
  selector: 'app-layout',
  standalone: true,
  imports: [
    RouterOutlet,
    RouterLink,
    RouterLinkActive,
    MatSidenavModule,
    MatToolbarModule,
    MatListModule,
    MatIconModule,
    MatButtonModule,
    MatMenuModule
  ],
  templateUrl: './layout.component.html',
  styleUrl: './layout.component.css'
})
export class LayoutComponent {

  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly breakpoints = inject(BreakpointObserver);

  readonly itens = ITENS_MENU;
  readonly email = this.auth.emailDoUsuario();
  readonly telaEstreita = signal(false);
  readonly menuAberto = signal(true);

  readonly titulo = toSignal(
    this.router.events.pipe(
      filter(evento => evento instanceof NavigationEnd),
      map(() => this.tituloAtual()),
      startWith(this.tituloAtual())
    ),
    { initialValue: '' }
  );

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

  private tituloAtual(): string {
    let rota: ActivatedRouteSnapshot = this.router.routerState.snapshot.root;
    while (rota.firstChild) {
      rota = rota.firstChild;
    }
    return (rota.data['titulo'] as string | undefined) ?? '';
  }
}

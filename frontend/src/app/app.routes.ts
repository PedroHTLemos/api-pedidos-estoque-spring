import { Routes } from '@angular/router';
import { authGuard } from './auth/auth.guard';

export const routes: Routes = [
  {
    path: 'login',
    loadComponent: () => import('./components/login/login.component').then(m => m.LoginComponent)
  },
  {
    path: 'cadastro',
    loadComponent: () => import('./components/cadastro/cadastro.component').then(m => m.CadastroComponent)
  },
  {
    path: '',
    loadComponent: () => import('./layout/layout.component').then(m => m.LayoutComponent),
    canActivate: [authGuard],
    children: [
      {
        path: '',
        loadComponent: () => import('./components/painel/painel.component').then(m => m.PainelComponent)
      },
      {
        path: 'empresas',
        loadComponent: () => import('./components/empresa/empresa.component').then(m => m.EmpresaComponent)
      },
      {
        path: 'fornecedores',
        loadComponent: () => import('./components/fornecedor/fornecedor.component').then(m => m.FornecedorComponent)
      },
      {
        path: 'relacoes',
        loadComponent: () => import('./components/empresa-fornecedor/empresa-fornecedor.component').then(m => m.EmpresaFornecedorComponent)
      },
      {
        path: 'produtos',
        loadComponent: () => import('./components/produto/produto.component').then(m => m.ProdutoComponent)
      },
      {
        path: 'pedidos',
        loadComponent: () => import('./components/pedido/pedido.component').then(m => m.PedidoComponent)
      }
    ]
  }
];

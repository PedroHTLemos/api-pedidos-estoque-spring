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
        data: { titulo: 'Início' },
        loadComponent: () => import('./components/home/home.component').then(m => m.HomeComponent)
      },
      {
        path: 'empresas',
        data: { titulo: 'Empresas' },
        loadComponent: () => import('./components/empresa/empresa.component').then(m => m.EmpresaComponent)
      },
      {
        path: 'fornecedores',
        data: { titulo: 'Fornecedores' },
        loadComponent: () => import('./components/fornecedor/fornecedor.component').then(m => m.FornecedorComponent)
      },
      {
        path: 'relacoes',
        data: { titulo: 'Relações' },
        loadComponent: () => import('./components/empresa-fornecedor/empresa-fornecedor.component').then(m => m.EmpresaFornecedorComponent)
      },
      {
        path: 'produtos',
        data: { titulo: 'Produtos' },
        loadComponent: () => import('./components/produto/produto.component').then(m => m.ProdutoComponent)
      },
      {
        path: 'pedidos',
        data: { titulo: 'Pedidos' },
        loadComponent: () => import('./components/pedido/pedido.component').then(m => m.PedidoComponent)
      }
    ]
  }
];

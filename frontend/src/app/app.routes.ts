import { Routes } from '@angular/router';
import { LayoutComponent } from './layout/layout.component';
import { HomeComponent } from './components/home/home.component';
import { EmpresaComponent } from './components/empresa/empresa.component';
import { FornecedorComponent } from './components/fornecedor/fornecedor.component';
import { EmpresaFornecedorComponent } from './components/empresa-fornecedor/empresa-fornecedor.component';
import { ProdutoComponent } from './components/produto/produto.component';
import { PedidoComponent } from './components/pedido/pedido.component';
import { LoginComponent } from './components/login/login.component';
import { CadastroComponent } from './components/cadastro/cadastro.component';
import { authGuard } from './auth/auth.guard';

export const routes: Routes = [
  { path: 'login', component: LoginComponent },
  { path: 'cadastro', component: CadastroComponent },
  {
    path: '',
    component: LayoutComponent,
    canActivate: [authGuard],
    children: [
      { path: '', component: HomeComponent },
      { path: 'empresas', component: EmpresaComponent },
      { path: 'fornecedores', component: FornecedorComponent },
      { path: 'relacoes', component: EmpresaFornecedorComponent },
      { path: 'produtos', component: ProdutoComponent },
      { path: 'pedidos', component: PedidoComponent }
    ]
  }
];

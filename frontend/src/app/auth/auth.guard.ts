import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from '../services/auth.service';

/** Permite acesso às rotas internas somente com token salvo; senão vai para /login. */
export const authGuard: CanActivateFn = () => {
  const auth = inject(AuthService);

  return auth.estaLogado() ? true : inject(Router).createUrlTree(['/login']);
};
